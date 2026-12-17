package view;

import java.math.BigDecimal;
import java.util.List;

import model.medical.Ordonnance;
import model.rendezvous.RendezVous;
import model.utilisateur.Consentement;
import model.utilisateur.Disponibilite;
import model.utilisateur.Patient;
import model.utilisateur.PatientSantePlus;

/** Vue console de l'espace patient : affiche le menu et les informations du patient. */
public class PatientView {
    // On réutilise la vue d'accueil pour lire le clavier (un seul Scanner dans l'appli)
    private final AccueilView vue;

    public PatientView(AccueilView vue) {
        this.vue = vue;
    }

    public String demanderChoix(Patient patient) {
        System.out.println();
        System.out.println("=== Espace patient ===");
        System.out.println("Bienvenue " + patient.getPrenom() + " " + patient.getNom() + " !");
        if (patient instanceof PatientSantePlus) {
            System.out.println("Abonnement : santé+");
            System.out.println("1. Renseigner mes informations administratives");
            System.out.println("2. Consulter mon historique de rendez-vous");
            System.out.println("3. Arrêter mon abonnement santé+");
            System.out.println("4. Définir mes disponibilités");
            System.out.println("5. Configurer mon compte et mes consentements");
            System.out.println("6. Paiement automatique d'un rendez-vous");
            System.out.println("7. Configuration du compte");
            System.out.println("8. Mes documents (factures, ordonnances et analyses)");
            System.out.println("9. Recherche avancée de médecins");
        } else {
            System.out.println("Abonnement : santé (gratuit)");
            System.out.println("1. Souscrire à santé+ (" + Patient.PRIX_SANTE_PLUS + " €)");
            System.out.println("2. Consulter mon historique de rendez-vous");
            System.out.println("3. Mes documents (factures, ordonnances et analyses)");
            System.out.println("4. Configuration du compte");
        }
        // Rendez-vous : pour tous les patients, santé et santé+ (des lettres pour ne pas gêner les numéros)
        System.out.println("r. Prendre rendez-vous");
        System.out.println("a. Annuler un rendez-vous");
        System.out.println("m. Voir les médecins d'une spécialité");
        System.out.println("f. Voir la fiche d'un médecin");
        System.out.println("p. Rechercher des médecins autour de moi");
        System.out.println("0. Se déconnecter");
        return vue.demanderTexte("Votre choix").strip();
    }

    // Pour créer la vue des rendez-vous avec le même clavier
    public AccueilView getAccueilView() {
        return vue;
    }

    public String demanderTexte(String libelle) {
        return vue.demanderTexte(libelle);
    }

    public void afficherInfosAdministratives(PatientSantePlus patient) {
        System.out.println("IBAN : " + patient.getIbanMasque());
        // tant que rien n'est renseigné, getMutuelle() renvoie null : on affiche un texte plus clair
        String mutuelle = patient.getMutuelle() == null ? "non renseignée" : patient.getMutuelle();
        System.out.println("Mutuelle : " + mutuelle);
        System.out.println("Pensez à votre carte Vitale ou à l'appli carte Vitale");
    }

    // US.P.S.6 : la liste de tous les rendez-vous du patient
    public void afficherHistorique(Patient patient) {
        afficherListeRendezVous("Mon historique de rendez-vous", patient.consulterHistorique());
    }

    public void afficherListeRendezVous(String titre, List<RendezVous> rendezVous) {
        System.out.println();
        System.out.println("--- " + titre + " ---");
        if (rendezVous.isEmpty()) {
            System.out.println("Aucun rendez-vous.");
            return;
        }
        for (int i = 0; i < rendezVous.size(); i++) {
            System.out.println((i + 1) + ". " + rendezVous.get(i));
        }
    }

    // US.P.S+.7 : mes documents, pour tous les patients. Un rendez-vous payé = une facture.
    public void afficherDocuments(Patient patient, List<Ordonnance> ordonnances) {
        System.out.println();
        System.out.println("--- Mes factures ---");
        int nombre = 0;
        for (RendezVous rdv : patient.consulterHistorique()) {
            if (rdv.getMontantPaye().compareTo(BigDecimal.ZERO) > 0) {
                nombre++;
                System.out.println(nombre + ". " + rdv.getCreneau() + " - Dr " + rdv.getNomMedecin()
                        + " (" + rdv.getSpecialite() + ") : " + rdv.getMontantPaye() + " € payés");
            }
        }
        if (nombre == 0) {
            System.out.println("Aucune facture pour l'instant.");
        }
        System.out.println();
        System.out.println("--- Mes ordonnances ---");
        if (ordonnances.isEmpty()) {
            System.out.println("Aucune ordonnance pour l'instant.");
        }
        for (Ordonnance ordonnance : ordonnances) {
            System.out.println("Ordonnance n°" + ordonnance.getId() + " du " + ordonnance.getDate()
                    + " (code à montrer en pharmacie : " + ordonnance.getCode() + ")");
            for (String medicament : ordonnance.getMedicaments()) {
                String etat = ordonnance.estDelivre(medicament) ? " (délivré)" : " (à retirer en pharmacie)";
                System.out.println("  - " + medicament + etat);
            }
            for (String specialiste : ordonnance.getSpecialistes()) {
                System.out.println("  - à consulter : " + specialiste);
            }
        }

        // Les analyses prescrites par le médecin (US.M.17), avec les résultats du laboratoire (US.M.10)
        System.out.println();
        System.out.println("--- Mes analyses ---");
        int nombreAnalyses = 0;
        for (Ordonnance ordonnance : ordonnances) {
            for (String analyse : ordonnance.getAnalyses()) {
                nombreAnalyses++;
                System.out.println(nombreAnalyses + ". " + analyse + " (ordonnance n°" + ordonnance.getId()
                        + " du " + ordonnance.getDate() + ")");
                // Un résultat est enregistré sous la forme "Glycémie : 0,9 g/L (Labo)"
                boolean resultatRecu = false;
                for (String resultat : ordonnance.getResultatsAnalyses()) {
                    if (resultat.startsWith(analyse + " : ")) {
                        System.out.println("  - résultat : " + resultat.substring(analyse.length() + 3));
                        resultatRecu = true;
                    }
                }
                if (!resultatRecu) {
                    System.out.println("  - résultat pas encore disponible");
                }
            }
        }
        if (nombreAnalyses == 0) {
            System.out.println("Aucune analyse pour l'instant.");
        }
    }

    // US.P.S+.5 : affiche les disponibilités numérotées (le numéro sert pour la suppression)
    public void afficherDisponibilites(List<Disponibilite> disponibilites) {
        System.out.println();
        System.out.println("--- Mes disponibilités ---");
        if (disponibilites.isEmpty()) {
            System.out.println("Aucune disponibilité enregistrée.");
        } else {
            for (int i = 0; i < disponibilites.size(); i++) {
                System.out.println((i + 1) + ". " + disponibilites.get(i));
            }
        }
    }

    public String demanderChoixDisponibilites() {
        System.out.println("a. Ajouter une disponibilité");
        System.out.println("s. Supprimer une disponibilité");
        System.out.println("0. Retour");
        return vue.demanderTexte("Votre choix").strip();
    }

    // US.P.S+.2 : affiche les informations du compte puis les consentements numérotés
    public void afficherCompte(PatientSantePlus patient) {
        System.out.println();
        System.out.println("--- Mon compte ---");
        System.out.println("Nom : " + patient.getNom());
        System.out.println("Prénom : " + patient.getPrenom());
        System.out.println("Date de naissance : " + patient.getDateNaissance());
        System.out.println("Adresse e-mail : " + patient.getEmail());
        System.out.println("Abonnement : santé+");
        afficherInfosAdministratives(patient);
        System.out.println("Disponibilités enregistrées : " + patient.consulterDisponibilites().size());
        System.out.println("Paiements automatiques : " + patient.nombrePaiementsAutomatiques()
                + " (total " + patient.totalPaiementsAutomatiques() + " €)");
        System.out.println();
        System.out.println("--- Mes consentements ---");
        Consentement[] tous = Consentement.values(); // tous les consentements de l'enum, dans l'ordre
        for (int i = 0; i < tous.length; i++) {
            String reponse = patient.aConsenti(tous[i]) ? "oui" : "non";
            System.out.println((i + 1) + ". [" + reponse + "] " + tous[i].getDescription());
        }
    }

    public String demanderChoixCompte() {
        System.out.println("Tapez le numéro d'un consentement pour le changer (oui <-> non).");
        System.out.println("i. Modifier mes informations administratives");
        System.out.println("0. Retour");
        return vue.demanderTexte("Votre choix").strip();
    }

    public boolean confirmer(String question) {
        String reponse = vue.demanderTexte(question + " (o/N)").strip(); // N en majuscule : Entrée = non
        return reponse.equalsIgnoreCase("o");
    }

    public void afficherMessage(String message) {
        vue.afficherMessage(message);
    }
}
