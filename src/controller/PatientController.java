package controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.CancellationException;

import model.medical.Ordonnance;
import model.paiement.Paiement;
import model.paiement.PaiementSimule;
import model.rendezvous.RendezVous;
import model.rendezvous.StatutRdv;
import model.specialite.Specialite;
import model.utilisateur.Consentement;
import model.utilisateur.Medecin;
import model.utilisateur.Patient;
import model.utilisateur.PatientSantePlus;
import persistence.JsonStorage;
import persistence.RendezVousStorage;
import view.PatientView;
import view.RendezVousView;

/** Espace patient : reçoit les choix du patient et appelle le modèle. */
public class PatientController {
    // US.P.S+.9 : jusqu'à 30 €, la consultation est remboursée. Au-dessus, c'est un dépassement d'honoraires.
    private static final BigDecimal TARIF_BASE = new BigDecimal("30");

    private final PatientView vue;
    private final UtilisateurController utilisateurs;
    private final MedecinController medecins;
    private final Paiement paiement;
    private final RendezVousStorage rendezVous;
    private final JsonStorage comptes;
    private final RendezVousController rendezVousController;
    private final RechercheMedecinController recherche;

    public PatientController(PatientView vue, UtilisateurController utilisateurs, MedecinController medecins) {
        this.vue = vue;
        this.utilisateurs = utilisateurs;
        this.medecins = medecins;
        this.paiement = new PaiementSimule(); // aucun vrai paiement en phase 1
        // Les rendez-vous sont sauvegardés dans leur propre fichier ; les médecins sont lus dans le fichier des comptes
        this.rendezVous = new RendezVousStorage(Path.of("data/rendezvous/rendezvous.txt"));
        this.comptes = new JsonStorage(Path.of("data/json/utilisateurs.json"));
        RendezVousView vueRendezVous = new RendezVousView(vue.getAccueilView());
        this.rendezVousController = new RendezVousController(vueRendezVous, comptes, rendezVous, paiement);
        this.recherche = new RechercheMedecinController(vueRendezVous, comptes, rendezVous, rendezVousController);
    }

    // Boucle de l'espace patient, jusqu'à la déconnexion (choix 0)
    public void ouvrirEspace(Patient patient) {
        // "patient" peut changer d'objet : souscrire ou résilier renvoie un nouveau patient
        rendezVousController.chargerHistorique(patient); // l'historique est relu depuis le fichier
        boolean continuer = true;
        while (continuer) {
            try {
                String choix = vue.demanderChoix(patient);
                String choixConfiguration = patient instanceof PatientSantePlus ? "7" : "4";
                if (choix.equals(choixConfiguration)) {
                    continuer = !utilisateurs.ouvrirConfigurationCompte(patient);
                } else if (choix.equalsIgnoreCase("r")) {  // US.P.S.4
                    rendezVousController.prendreRendezVous(patient);
                } else if (choix.equalsIgnoreCase("a")) {   // US.P.S.5 et US.P.S.8
                    rendezVousController.annulerRendezVous(patient);
                } else if (choix.equalsIgnoreCase("m")) {   // US.P.S.2
                    rendezVousController.consulterMedecinsParSpecialite();
                } else if (choix.equalsIgnoreCase("f")) {   // US.P.S.3
                    recherche.consulterFiche();
                } else if (choix.equalsIgnoreCase("p")) {   // US.P.S.1
                    medecins.consulterMedecinsProches();
                } else if (choix.equals("0")) {
                    vue.afficherMessage("Tu es déconnecté.");
                    continuer = false;
                } else if (patient instanceof PatientSantePlus) {
                    patient = traiterChoixSantePlus((PatientSantePlus) patient, choix);
                } else {
                    patient = traiterChoixSante(patient, choix);
                }
            } catch (CancellationException annulation) {
                continue;
            } catch (IllegalArgumentException erreur) {
                // Une saisie invalide (ex. IBAN) ne doit pas faire planter l'appli
                vue.afficherMessage("Erreur : " + erreur.getMessage());
            } catch (NoSuchElementException erreur) {
                continuer = false; // fin de la saisie clavier
            }
        }
    }

    // Menu du patient santé (gratuit)
    private Patient traiterChoixSante(Patient patient, String choix) {
        switch (choix) {
            case "1": // US.P.S.7 : souscrire à santé+
                if (vue.confirmer("Payer " + Patient.PRIX_SANTE_PLUS + " € pour passer en santé+ ?")) {
                    return patient.souscrireSantePlus(paiement);
                }
                vue.afficherMessage("Souscription annulée.");
                return patient;
            case "2": // US.P.S.6 : historique
                vue.afficherHistorique(patient);
                return patient;
            case "3": // mes documents : tous les patients ont accès à leurs données de santé
                vue.afficherDocuments(patient, chercherOrdonnances(patient));
                return patient;
            default:
                vue.afficherMessage("Choix invalide.");
                return patient;
        }
    }

    // Menu du patient santé+
    private Patient traiterChoixSantePlus(PatientSantePlus patient, String choix) {
        switch (choix) {
            case "1": // US.P.S+.8 : informations administratives
                renseignerInfosAdministratives(patient);
                return patient;
            case "2": // US.P.S.6 : historique
                vue.afficherHistorique(patient);
                return patient;
            case "3": // US.P.S+.1 : arrêter l'abonnement
                if (vue.confirmer("Voulez-vous vraiment arrêter votre abonnement santé+ ?")) {
                    return patient.resilierSantePlus();
                }
                vue.afficherMessage("Vous restez santé+.");
                return patient;
            case "4": // US.P.S+.5 : définir mes disponibilités
                gererDisponibilites(patient);
                return patient;
            case "5": // US.P.S+.2 : configurer mon compte et mes consentements
                configurerCompte(patient);
                return patient;
            case "6": // US.P.S+.9 : paiement automatique du reste à charge d'un rendez-vous
                try {
                    simulerPaiementAutomatique(patient);
                } catch (IOException erreur) {
                    vue.afficherMessage("Impossible d'enregistrer le paiement : " + erreur.getMessage());
                }
                return patient;
            case "8": // US.P.S+.7 : mes documents (factures, ordonnances et analyses)
                vue.afficherDocuments(patient, chercherOrdonnances(patient));
                return patient;
            case "9": // US.P.S+.4 : recherche avancée
                recherche.rechercheAvancee(patient);
                return patient;
            default:
                vue.afficherMessage("Choix invalide.");
                return patient;
        }
    }

    // US.P.S+.8 : utilisé par le menu santé+ (choix 1) et par la configuration du compte (US.P.S+.2)
    private void renseignerInfosAdministratives(PatientSantePlus patient) {
        // RGPD : on explique à quoi sert chaque donnée, et on ne la garde que si le patient répond oui
        vue.afficherMessage("Si vous répondez non, la donnée n'est pas gardée (et elle est effacée si elle l'était déjà).");

        vue.afficherMessage("IBAN : il sert seulement au paiement automatique de vos consultations.");
        String iban = vue.confirmer("Voulez-vous enregistrer votre IBAN ?") ? vue.demanderTexte("IBAN") : null;

        vue.afficherMessage("Mutuelle : elle sert au remboursement complémentaire de vos consultations.");
        String mutuelle = vue.confirmer("Voulez-vous enregistrer votre mutuelle ?") ? vue.demanderTexte("Mutuelle") : null;

        // Attendre la fin des deux saisies avant de modifier le compte en cas d’annulation.
        if (iban == null) patient.effacerIban();
        else patient.enregistrerIban(iban);
        if (mutuelle == null) patient.effacerMutuelle();
        else patient.enregistrerMutuelle(mutuelle);
        vue.afficherInfosAdministratives(patient);
    }

    // ===== US.P.S+.9 : paiement automatique =====
    // Le patient choisit un de ses rendez-vous, puis le dépassement d'honoraires est réglé depuis son compte.
    // Le prix vient des honoraires du médecin (US.M.04).
    private void simulerPaiementAutomatique(PatientSantePlus patient) throws IOException {
        // Les rendez-vous pas annulés et pas encore payés
        List<RendezVous> aPayer = new ArrayList<>();
        for (RendezVous rdv : patient.consulterHistorique()) {
            if (rdv.getStatut() != StatutRdv.ANNULE && rdv.getMontantPaye().compareTo(BigDecimal.ZERO) == 0) {
                aPayer.add(rdv);
            }
        }
        if (aPayer.isEmpty()) {
            vue.afficherMessage("Aucun rendez-vous à régler.");
            return;
        }
        int numero = vue.getAccueilView().selection("Rendez-vous à régler", aPayer.stream().map(Object::toString).toList());
        if (numero == 0) {
            return;
        }
        if (numero < 1 || numero > aPayer.size()) {
            throw new IllegalArgumentException("Numéro inexistant.");
        }
        RendezVous rdv = aPayer.get(numero - 1);

        BigDecimal prix = chercherHonoraires(rdv);
        if (prix != null) {
            vue.afficherMessage("Honoraires du Dr " + rdv.getNomMedecin() + " (" + rdv.getSpecialite() + ") : " + prix + " €");
        } else {
            // Le médecin n'a pas encore défini ses honoraires : on demande le prix
            prix = lireMontant(vue.demanderTexte("Prix de la consultation, dépassements inclus (€)"));
        }
        // Dépassement = prix - 30 € (0 si le prix est plus bas)
        BigDecimal depassement = patient.payerResteACharge(prix, TARIF_BASE, paiement);
        if (depassement.compareTo(BigDecimal.ZERO) == 0) {
            vue.afficherMessage("Pas de dépassement d'honoraires : rien à payer.");
        } else {
            rdv.enregistrerPaiement(depassement); // le rendez-vous payé devient une facture (US.P.S+.7)
            rendezVous.enregistrer(rdv);
            vue.afficherMessage("Dépassement de " + depassement + " € réglé automatiquement depuis votre compte et versé au médecin.");
        }
        vue.afficherMessage("Total déjà réglé automatiquement : " + patient.totalPaiementsAutomatiques() + " €");
    }

    // Les honoraires du médecin pour la spécialité du rendez-vous, ou null s'ils ne sont pas définis
    private BigDecimal chercherHonoraires(RendezVous rdv) throws IOException {
        for (Medecin medecin : comptes.listerMedecins()) {
            if (medecin.getId().equals(rdv.getIdMedecin())) {
                for (Specialite specialite : medecin.getSpecialites()) {
                    if (specialite.getLibelle().equals(rdv.getSpecialite())) {
                        return specialite.getHonoraires();
                    }
                }
            }
        }
        return null;
    }

    // ===== US.P.S+.7 : les ordonnances du patient =====
    // Les ordonnances sont numérotées 1, 2, 3... : on les parcourt et on garde celles du patient.
    private List<Ordonnance> chercherOrdonnances(Patient patient) {
        List<Ordonnance> resultat = new ArrayList<>();
        long numero = 1;
        Ordonnance ordonnance = Ordonnance.trouver(numero);
        while (ordonnance != null) {
            if (ordonnance.getIdPatient().equals(patient.getId())) {
                resultat.add(ordonnance);
            }
            numero++;
            ordonnance = Ordonnance.trouver(numero);
        }
        return resultat;
    }

    // Accepte "25", "25.50" ou "25,50" (virgule à la française)
    static BigDecimal lireMontant(String saisie) {
        BigDecimal montant;
        try {
            montant = new BigDecimal(saisie.strip().replace(",", "."));
        } catch (NumberFormatException erreur) {
            throw new IllegalArgumentException("Montant invalide : écrivez par exemple 25,50.");
        }
        // pas plus de 2 chiffres après la virgule : on paie en centimes
        if (montant.scale() > 2) {
            throw new IllegalArgumentException("Montant invalide : 2 chiffres après la virgule au maximum.");
        }
        return montant;
    }

    // ===== US.P.S+.2 : configurer mon compte et mes consentements =====
    // Sous-menu : on affiche le compte, puis le patient change un consentement ou ses infos, jusqu'au retour (0)
    private void configurerCompte(PatientSantePlus patient) {
        boolean continuer = true;
        while (continuer) {
            vue.afficherCompte(patient);
            String choix = vue.demanderChoixCompte();
            try {
                if (choix.equals("0")) {
                    continuer = false;
                } else if (choix.equalsIgnoreCase("i")) {
                    renseignerInfosAdministratives(patient);
                } else {
                    Consentement consentement = lireConsentement(choix);
                    utilisateurs.changerConsentement(patient, consentement);
                }
            } catch (IllegalArgumentException erreur) {
                vue.afficherMessage("Erreur : " + erreur.getMessage());
            }
        }
    }

    // "1" -> le premier consentement de l'enum, "2" -> le deuxième, etc.
    private Consentement lireConsentement(String saisie) {
        int numero = lireNombre(saisie);
        Consentement[] tous = Consentement.values();
        if (numero < 1 || numero > tous.length) {
            throw new IllegalArgumentException("Numéro de consentement inexistant.");
        }
        return tous[numero - 1]; // le tableau commence à l'indice 0
    }

    // ===== US.P.S+.5 : définir mes disponibilités =====
    // Petit sous-menu : on affiche la liste, puis on ajoute ou supprime, jusqu'au retour (0)
    private void gererDisponibilites(PatientSantePlus patient) {
        boolean continuer = true;
        while (continuer) {
            vue.afficherDisponibilites(patient.consulterDisponibilites());
            String choix = vue.demanderChoixDisponibilites();
            try {
                if (choix.equalsIgnoreCase("a")) {
                    vue.afficherMessage("Vos disponibilités servent à la réservation semi-automatique de vos rendez-vous.");
                    int numero = vue.getAccueilView().selection("Jour de la semaine",
                            List.of("Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi", "Dimanche"));
                    if (numero == 0) continue;
                    DayOfWeek jour = DayOfWeek.of(numero);
                    String[] plage = vue.getAccueilView().champs("Mes horaires", "Début (ex. 09:00)", "Fin (ex. 12:00)");
                    LocalTime debut = lireHeure(plage[0]);
                    LocalTime fin = lireHeure(plage[1]);
                    patient.ajouterDisponibilite(jour, debut, fin);
                    vue.afficherMessage("Disponibilité ajoutée.");
                } else if (choix.equalsIgnoreCase("s")) {
                    int numero = vue.getAccueilView().selection("Disponibilité à supprimer",
                            patient.consulterDisponibilites().stream().map(Object::toString).toList());
                    if (numero == 0) continue;
                    patient.supprimerDisponibilite(numero);
                    vue.afficherMessage("Disponibilité supprimée.");
                } else if (choix.equals("0")) {
                    continuer = false;
                } else {
                    vue.afficherMessage("Choix invalide.");
                }
            } catch (IllegalArgumentException erreur) {
                // une erreur de saisie ne fait pas quitter le sous-menu
                vue.afficherMessage("Erreur : " + erreur.getMessage());
            }
        }
    }

    // Accepte "09:00", "9:00", "9h00", "9h" ou "9"
    static LocalTime lireHeure(String saisie) {
        String texte = saisie.strip().toLowerCase().replace("h", ":");
        if (!texte.contains(":")) {
            texte = texte + ":"; // "9" devient "9:"
        }
        if (texte.endsWith(":")) {
            texte = texte + "00"; // "9:" devient "9:00"
        }
        if (texte.indexOf(':') == 1) {
            texte = "0" + texte; // "9:00" devient "09:00"
        }
        try {
            return LocalTime.parse(texte);
        } catch (DateTimeParseException erreur) {
            throw new IllegalArgumentException("Heure invalide : écrivez par exemple 09:00.");
        }
    }

    private static int lireNombre(String saisie) {
        try {
            return Integer.parseInt(saisie.strip());
        } catch (NumberFormatException erreur) {
            throw new IllegalArgumentException("Merci d'entrer un nombre.");
        }
    }
}
