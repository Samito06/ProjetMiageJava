package view;

import java.util.List;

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
        } else {
            System.out.println("Abonnement : santé (gratuit)");
            System.out.println("1. Souscrire à santé+ (" + Patient.PRIX_SANTE_PLUS + " €)");
            System.out.println("2. Consulter mon historique de rendez-vous");
        }
        System.out.println("0. Se déconnecter");
        return vue.demanderTexte("Votre choix").strip();
    }

    public String demanderTexte(String libelle) {
        return vue.demanderTexte(libelle);
    }

    public void afficherInfosAdministratives(PatientSantePlus patient) {
        System.out.println("IBAN : " + patient.getIbanMasque());
        System.out.println("N° de sécurité sociale : " + patient.getNumeroSecuMasque());
        System.out.println("Mutuelle : " + patient.getMutuelle());
    }

    public void afficherHistorique(Patient patient) {
        if (patient.nombreRendezVous() == 0) {
            System.out.println("Vous n'avez encore aucun rendez-vous.");
        } else {
            System.out.println("Vous avez " + patient.nombreRendezVous() + " rendez-vous dans votre historique.");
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

    public boolean confirmer(String question) {
        String reponse = vue.demanderTexte(question + " (o/n)").strip();
        return reponse.equalsIgnoreCase("o");
    }

    public void afficherMessage(String message) {
        vue.afficherMessage(message);
    }
}
