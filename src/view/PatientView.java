package view;

import java.math.BigDecimal;
import java.util.List;

import model.medical.Ordonnance;
import model.rendezvous.RendezVous;
import model.utilisateur.Consentement;
import model.utilisateur.Disponibilite;
import model.utilisateur.Patient;
import model.utilisateur.PatientSantePlus;

/** Vue graphique de l'espace patient : affiche le menu et les informations du patient. */
public class PatientView {
    private final AccueilView vue;
    private final Fenetre page;

    public PatientView(AccueilView vue) {
        this.vue = vue;
        this.page = vue.page;
    }

    public String demanderChoix(Patient patient) {
        String abonnement = patient instanceof PatientSantePlus ? "Santé+" : "Santé";
        page.menu("Espace patient", patient.getPrenom() + " " + patient.getNom() + "   •   " + abonnement);
        page.principale("r", "Prendre rendez-vous");
        page.action("a", "Annuler un rendez-vous");
        page.action("p", "Médecins à proximité");
        page.action("m", "Médecins par spécialité");
        page.action("f", "Consulter une fiche médecin");
        if (patient instanceof PatientSantePlus) {
            page.action("1", "Informations administratives");
            page.action("2", "Historique de mes rendez-vous");
            page.action("3", "Arrêter mon abonnement santé+");
            page.action("4", "Définir mes disponibilités");
            page.action("5", "Mon compte Santé+ et mes consentements");
            page.action("6", "Paiement automatique d'un rendez-vous");
            page.action("7", "Mon compte");
            page.action("8", "Mes documents");
            page.action("9", "Recherche avancée de médecins");
        } else {
            page.action("1", "Souscrire à santé+ (" + Patient.PRIX_SANTE_PLUS + " €)");
            page.action("2", "Historique de mes rendez-vous");
            page.action("3", "Mes documents");
            page.action("4", "Mon compte");
        }
        page.action("0", "Se déconnecter");
        return page.choisir();
    }

    public AccueilView getAccueilView() {
        return vue;
    }

    public String demanderTexte(String libelle) {
        return vue.demanderTexte(libelle);
    }

    public void afficherInfosAdministratives(PatientSantePlus patient) {
        page.ligne("IBAN : " + patient.getIbanMasque());
        // tant que rien n'est renseigné, getMutuelle() renvoie null : on affiche un texte plus clair
        String mutuelle = patient.getMutuelle() == null ? "non renseignée" : patient.getMutuelle();
        page.ligne("Mutuelle : " + mutuelle);
        page.ligne("Pensez à votre carte Vitale ou à l'appli carte Vitale");
    }

    // US.P.S.6 : la liste de tous les rendez-vous du patient
    public void afficherHistorique(Patient patient) {
        afficherListeRendezVous("Mon historique de rendez-vous", patient.consulterHistorique());
    }

    public void afficherListeRendezVous(String titre, List<RendezVous> rendezVous) {
        page.titre(titre);
        if (rendezVous.isEmpty()) {
            page.ligne("Aucun rendez-vous.");
            return;
        }
        for (int i = 0; i < rendezVous.size(); i++) {
            page.ligne((i + 1) + ". " + rendezVous.get(i));
        }
    }

    // US.P.S+.7 : mes documents, pour tous les patients. Un rendez-vous payé = une facture.
    public void afficherDocuments(Patient patient, List<Ordonnance> ordonnances) {
        page.titre("Mes factures");
        int nombre = 0;
        for (RendezVous rdv : patient.consulterHistorique()) {
            if (rdv.getMontantPaye().compareTo(BigDecimal.ZERO) > 0) {
                nombre++;
                page.ligne(nombre + ". " + rdv.getCreneau() + " - Dr " + rdv.getNomMedecin()
                        + " (" + rdv.getSpecialite() + ") : " + rdv.getMontantPaye() + " € payés");
            }
        }
        if (nombre == 0) {
            page.ligne("Aucune facture pour l'instant.");
        }
        page.titre("Mes ordonnances");
        if (ordonnances.isEmpty()) {
            page.ligne("Aucune ordonnance pour l'instant.");
        }
        for (Ordonnance ordonnance : ordonnances) {
            page.ligne("Ordonnance n°" + ordonnance.getId() + " du " + ordonnance.getDate()
                    + " (code à montrer en pharmacie : " + ordonnance.getCode() + ")");
            for (String medicament : ordonnance.getMedicaments()) {
                String etat = ordonnance.estDelivre(medicament) ? " (délivré)" : " (à retirer en pharmacie)";
                page.ligne("  - " + medicament + etat);
            }
            for (String specialiste : ordonnance.getSpecialistes()) {
                page.ligne("  - à consulter : " + specialiste);
            }
        }

        // Les analyses prescrites par le médecin (US.M.17), avec les résultats du laboratoire (US.M.10)
        page.titre("Mes analyses");
        int nombreAnalyses = 0;
        for (Ordonnance ordonnance : ordonnances) {
            for (String analyse : ordonnance.getAnalyses()) {
                nombreAnalyses++;
                page.ligne(nombreAnalyses + ". " + analyse + " (ordonnance n°" + ordonnance.getId()
                        + " du " + ordonnance.getDate() + ")");
                // Un résultat est enregistré sous la forme "Glycémie : 0,9 g/L (Labo)"
                boolean resultatRecu = false;
                for (String resultat : ordonnance.getResultatsAnalyses()) {
                    if (resultat.startsWith(analyse + " : ")) {
                        page.ligne("  - résultat : " + resultat.substring(analyse.length() + 3));
                        resultatRecu = true;
                    }
                }
                if (!resultatRecu) {
                    page.ligne("  - résultat pas encore disponible");
                }
            }
        }
        if (nombreAnalyses == 0) {
            page.ligne("Aucune analyse pour l'instant.");
        }
    }

    // US.P.S+.5 : affiche les disponibilités numérotées (le numéro sert pour la suppression)
    public void afficherDisponibilites(List<Disponibilite> disponibilites) {
        page.menu("Mes disponibilités");
        if (disponibilites.isEmpty()) {
            page.ligne("Aucune disponibilité enregistrée.");
        } else {
            for (int i = 0; i < disponibilites.size(); i++) {
                page.ligne((i + 1) + ". " + disponibilites.get(i));
            }
        }
    }

    public String demanderChoixDisponibilites() {
        page.action("a", "Ajouter une disponibilité");
        page.action("s", "Supprimer une disponibilité");
        page.action("0", "Retour");
        return page.choisir();
    }

    // US.P.S+.2 : affiche les informations du compte puis les consentements numérotés
    public void afficherCompte(PatientSantePlus patient) {
        page.menu("Mon compte");
        page.ligne("Nom : " + patient.getNom());
        page.ligne("Prénom : " + patient.getPrenom());
        page.ligne("Date de naissance : " + patient.getDateNaissance());
        page.ligne("Adresse e-mail : " + patient.getEmail());
        page.ligne("Abonnement : santé+");
        afficherInfosAdministratives(patient);
        page.ligne("Disponibilités enregistrées : " + patient.consulterDisponibilites().size());
        page.ligne("Paiements automatiques : " + patient.nombrePaiementsAutomatiques()
                + " (total " + patient.totalPaiementsAutomatiques() + " €)");
        page.titre("Mes consentements");
        Consentement[] tous = Consentement.values(); // tous les consentements de l'enum, dans l'ordre
        for (int i = 0; i < tous.length; i++) {
            String reponse = patient.aConsenti(tous[i]) ? "oui" : "non";
            page.action(String.valueOf(i + 1), "[" + reponse + "] " + tous[i].getDescription());
        }
    }

    public String demanderChoixCompte() {
        page.ligne("Sélectionnez un consentement pour le modifier.");
        page.action("i", "Modifier mes informations administratives");
        page.action("0", "Retour");
        return page.choisir();
    }

    public boolean confirmer(String question) {
        return page.confirmer(question);
    }

    public void afficherMessage(String message) {
        vue.afficherMessage(message);
    }
}
