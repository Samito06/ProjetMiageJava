package controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;

import model.paiement.Paiement;
import model.rendezvous.Creneau;
import model.rendezvous.PolitiqueAnnulation;
import model.rendezvous.PolitiqueSeanceDue;
import model.rendezvous.RendezVous;
import model.specialite.Specialite;
import model.utilisateur.Medecin;
import model.utilisateur.Patient;
import persistence.JsonStorage;
import persistence.RendezVousStorage;
import view.RendezVousView;

/**
 * Rendez-vous côté patient :
 * US.P.S.2 (médecins par spécialité), US.P.S.4 (prendre), US.P.S.5 (annuler), US.P.S.8 (politique d'annulation).
 */
public class RendezVousController {
    // Tant que le médecin ne choisit pas encore sa politique (US.M.05), on applique celle-ci par défaut :
    // annulation moins de 24 h avant = séance de 30 € due.
    static final PolitiqueAnnulation POLITIQUE_PAR_DEFAUT =
            new PolitiqueSeanceDue(24, new BigDecimal("30.00"));

    private final RendezVousView vue;
    private final JsonStorage comptes;
    private final RendezVousStorage stockage;
    private final Paiement paiement;

    public RendezVousController(RendezVousView vue, JsonStorage comptes, RendezVousStorage stockage, Paiement paiement) {
        this.vue = vue;
        this.comptes = comptes;
        this.stockage = stockage;
        this.paiement = paiement;
    }

    // Au moment de la connexion : on remet dans l'historique du patient ses rendez-vous enregistrés
    public void chargerHistorique(Patient patient) {
        try {
            for (RendezVous rdv : stockage.lirePourPatient(patient.getId())) {
                patient.ajouterRendezVous(rdv);
            }
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible de lire vos rendez-vous : " + erreur.getMessage());
        }
    }

    // ===== US.P.S.2 : filtrer les médecins par spécialité =====
    public void consulterMedecinsParSpecialite() {
        String specialite = choisirSpecialite();
        if (specialite == null) {
            return;
        }
        vue.afficherMedecins(medecinsDeLaSpecialite(specialite));
    }

    // ===== US.P.S.4 : prendre rendez-vous =====
    public void prendreRendezVous(Patient patient) {
        // 1. On choisit la spécialité, puis un médecin de cette spécialité
        String specialite = choisirSpecialite();
        if (specialite == null) {
            return;
        }
        List<Medecin> medecins = medecinsDeLaSpecialite(specialite);
        vue.afficherMedecins(medecins);
        if (medecins.isEmpty()) {
            return;
        }
        int numero = lireNumero(vue.demanderTexte("Numéro du médecin (0 pour annuler)"), medecins.size());
        if (numero == 0) {
            return;
        }
        Medecin medecin = medecins.get(numero - 1);

        // 2. US.P.S.8 : le patient sait s'il peut reprendre rendez-vous avec ce médecin
        if (!verifierPeutReprendre(patient, medecin)) {
            return;
        }

        // 3. Le jour, l'heure et le motif
        LocalDate jour = lireDate(vue.demanderTexte("Date (JJ/MM/AAAA)"));
        LocalTime heure = PatientController.lireHeure(vue.demanderTexte("Heure (ex. 09:30)"));
        Creneau creneau = Creneau.consultation(jour, heure);
        vue.afficherMessage("Le motif sera lu par le médecin pour préparer la consultation : écrivez seulement le nécessaire.");
        String motif = vue.demanderTexte("Motif de la consultation");

        // 4. On vérifie que le médecin est disponible (US.M.03) et que le médecin et le patient sont libres
        try {
            if (!medecin.estDisponible(specialite, creneau)) {
                throw new IllegalArgumentException("Le médecin n'est pas disponible à ce moment-là.");
            }
            for (RendezVous rdv : stockage.lirePourMedecin(medecin.getId())) {
                if (rdv.occupe(creneau)) {
                    throw new IllegalArgumentException("Ce créneau est déjà pris chez ce médecin.");
                }
            }
            for (RendezVous rdv : patient.consulterHistorique()) {
                if (rdv.occupe(creneau)) {
                    throw new IllegalArgumentException("Vous avez déjà un rendez-vous à ce moment-là.");
                }
            }

            // 5. On crée le rendez-vous (le constructeur vérifie le motif et la date)
            RendezVous rdv = new RendezVous(patient.getId(), medecin.getId(),
                    medecin.getNom() + " " + medecin.getPrenom(), specialite, creneau, motif);
            // Le patient connaît la règle d'annulation du médecin AVANT de confirmer
            vue.afficherMessage("Règle d'annulation du médecin : " + POLITIQUE_PAR_DEFAUT.getDescription());
            if (!vue.confirmer("Confirmer le rendez-vous du " + creneau + " ?")) {
                vue.afficherMessage("Rendez-vous non pris.");
                return;
            }
            stockage.enregistrer(rdv);
            patient.ajouterRendezVous(rdv);
            vue.afficherMessage("Rendez-vous confirmé : " + rdv);
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible d'enregistrer le rendez-vous : " + erreur.getMessage());
        }
    }

    // ===== US.P.S.5 : annuler un rendez-vous =====
    public void annulerRendezVous(Patient patient) {
        List<RendezVous> aVenir = new ArrayList<>();
        for (RendezVous rdv : patient.consulterHistorique()) {
            if (rdv.estAVenir()) {
                aVenir.add(rdv);
            }
        }
        vue.afficherRendezVous("Mes rendez-vous à venir", aVenir);
        if (aVenir.isEmpty()) {
            return;
        }
        int numero = lireNumero(vue.demanderTexte("Numéro du rendez-vous à annuler (0 pour revenir)"), aVenir.size());
        if (numero == 0) {
            return;
        }
        RendezVous rdv = aVenir.get(numero - 1);

        // US.P.S.8 : on prévient le patient de la règle du médecin AVANT qu'il confirme
        vue.afficherMessage("Règle du médecin : " + POLITIQUE_PAR_DEFAUT.getDescription());
        if (!vue.confirmer("Annuler le rendez-vous du " + rdv.getCreneau() + " ?")) {
            vue.afficherMessage("Le rendez-vous est conservé.");
            return;
        }
        rdv.annuler();
        POLITIQUE_PAR_DEFAUT.appliquer(rdv);
        try {
            stockage.enregistrer(rdv); // le créneau est libéré pour les autres patients
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible d'enregistrer l'annulation : " + erreur.getMessage());
            return;
        }
        vue.afficherMessage("Rendez-vous annulé, le créneau est libéré.");

        // US.P.S.8 : le patient est informé de la conséquence
        if (rdv.getMontantDu().compareTo(BigDecimal.ZERO) > 0) {
            vue.afficherMessage("Annulation tardive : la séance de " + rdv.getMontantDu()
                    + " € est due. Vous devrez la payer avant de reprendre rendez-vous avec ce médecin.");
        }
        if (rdv.estADecider()) {
            vue.afficherMessage("Le médecin est prévenu : il pourra vous bloquer jusqu'à une date qu'il fixe."
                    + " Vous pourrez contester ce blocage.");
        } else if (rdv.getMontantDu().compareTo(BigDecimal.ZERO) == 0) {
            vue.afficherMessage("Annulation dans les délais : rien à payer.");
        }
    }

    // US.P.S.8 : vrai si le patient peut reprendre rendez-vous avec ce médecin
    private boolean verifierPeutReprendre(Patient patient, Medecin medecin) {
        for (RendezVous rdv : patient.consulterHistorique()) {
            if (!rdv.getIdMedecin().equals(medecin.getId())) {
                continue; // un rendez-vous avec un autre médecin ne compte pas
            }
            if (rdv.estBloquant()) {
                vue.afficherMessage("Bloqué jusqu'au " + rdv.getBloqueJusquau().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                        + " par ce médecin, après une annulation tardive.");
                if (rdv.estConteste()) {
                    vue.afficherMessage("Votre contestation est en attente de réponse du médecin.");
                } else if (vue.confirmer("Contester ce blocage ?")) {
                    rdv.contester();
                    try {
                        stockage.enregistrer(rdv);
                        vue.afficherMessage("Contestation envoyée au médecin.");
                    } catch (IOException erreur) {
                        vue.afficherMessage("Impossible d'enregistrer la contestation : " + erreur.getMessage());
                    }
                }
                return false;
            }
            if (rdv.getMontantDu().compareTo(BigDecimal.ZERO) > 0) {
                vue.afficherMessage("Vous devez encore " + rdv.getMontantDu() + " € à ce médecin (annulation tardive).");
                if (!vue.confirmer("Payer maintenant ?")) {
                    return false;
                }
                paiement.payer(rdv.getMontantDu());
                rdv.reglerSeanceDue();
                try {
                    stockage.enregistrer(rdv);
                } catch (IOException erreur) {
                    vue.afficherMessage("Impossible d'enregistrer le paiement : " + erreur.getMessage());
                    return false;
                }
            }
        }
        return true;
    }

    // ----- Petites méthodes d'aide -----

    // Le patient choisit une spécialité dans la liste. Renvoie null s'il annule.
    // (sans "private" : RechercheMedecinController s'en sert aussi)
    String choisirSpecialite() {
        List<String> libelles = Specialite.listerLibelles();
        vue.afficherListe("Spécialités", libelles);
        int numero = lireNumero(vue.demanderTexte("Numéro de la spécialité (0 pour annuler)"), libelles.size());
        if (numero == 0) {
            return null;
        }
        return libelles.get(numero - 1);
    }

    // Les médecins inscrits qui ont cette spécialité
    List<Medecin> medecinsDeLaSpecialite(String specialite) {
        List<Medecin> resultat = new ArrayList<>();
        try {
            for (Medecin medecin : comptes.listerMedecins()) {
                for (Specialite s : medecin.getSpecialites()) {
                    if (s.getLibelle().equals(specialite)) {
                        resultat.add(medecin);
                    }
                }
            }
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible de lire la liste des médecins : " + erreur.getMessage());
        }
        return resultat;
    }

    // Lit un numéro entre 0 et max (0 = annuler)
    static int lireNumero(String saisie, int max) {
        int numero;
        try {
            numero = Integer.parseInt(saisie);
        } catch (NumberFormatException erreur) {
            throw new IllegalArgumentException("Merci d'entrer un nombre.");
        }
        if (numero < 0 || numero > max) {
            throw new IllegalArgumentException("Numéro inexistant.");
        }
        return numero;
    }

    // "21/12/2026" -> une date
    static LocalDate lireDate(String saisie) {
        try {
            // STRICT : une date qui n'existe pas (ex. 31/02) est refusée au lieu d'être corrigée
            return LocalDate.parse(saisie, DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT));
        } catch (DateTimeParseException erreur) {
            throw new IllegalArgumentException("Date invalide : écrivez par exemple 21/12/2026.");
        }
    }
}
