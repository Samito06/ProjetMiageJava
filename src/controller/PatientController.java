package controller;

import java.util.NoSuchElementException;

import model.paiement.Paiement;
import model.paiement.PaiementSimule;
import model.utilisateur.Patient;
import model.utilisateur.PatientSantePlus;
import view.PatientView;

/** Espace patient : reçoit les choix du patient et appelle le modèle. */
public class PatientController {
    private final PatientView vue;
    private final Paiement paiement;

    public PatientController(PatientView vue) {
        this.vue = vue;
        this.paiement = new PaiementSimule(); // aucun vrai paiement en phase 1
    }

    // Boucle de l'espace patient, jusqu'à la déconnexion (choix 0)
    public void ouvrirEspace(Patient patient) {
        // "patient" peut changer d'objet : souscrire ou résilier renvoie un nouveau patient
        boolean continuer = true;
        while (continuer) {
            try {
                String choix = vue.demanderChoix(patient);
                if (choix.equals("0")) {
                    vue.afficherMessage("Tu es déconnecté.");
                    continuer = false;
                } else if (choix.equals("4")) {
                    vue.afficherConfigurationCompte(patient);
                } else if (patient instanceof PatientSantePlus) {
                    patient = traiterChoixSantePlus((PatientSantePlus) patient, choix);
                } else {
                    patient = traiterChoixSante(patient, choix);
                }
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
            default:
                vue.afficherMessage("Choix invalide.");
                return patient;
        }
    }

    // Menu du patient santé+
    private Patient traiterChoixSantePlus(PatientSantePlus patient, String choix) {
        switch (choix) {
            case "1": // US.P.S+.8 : informations administratives
                String iban = vue.demanderTexte("IBAN");
                String mutuelle = vue.demanderTexte("Mutuelle");
                String numeroSecu = vue.demanderTexte("N° de sécurité sociale");
                patient.renseignerInfosAdministratives(iban, mutuelle, numeroSecu);
                vue.afficherInfosAdministratives(patient);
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
            default:
                vue.afficherMessage("Choix invalide.");
                return patient;
        }
    }
}
