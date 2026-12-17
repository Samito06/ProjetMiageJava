package view;

import java.util.List;

import model.utilisateur.Medecin;
import model.utilisateur.Moderateur;

/** Vue console de l'espace modérateur : affiche les menus, médecins et documents. */
public class ModerateurView {
    private final AccueilView vue;

    public ModerateurView(AccueilView vue) {
        this.vue = vue;
    }

    public String demanderChoix(Moderateur moderateur) {
        System.out.println();
        System.out.println("=== Espace modérateur ===");
        System.out.println("Bienvenue " + moderateur.getPrenom() + " " + moderateur.getNom() + " !");
        System.out.println("1. Vérifier les documents d'un médecin");
        System.out.println("2. Valider ou refuser le profil d'un médecin");
        System.out.println("3. Consulter les dossiers en attente");
        System.out.println("4. Configuration du compte");
        System.out.println("0. Se déconnecter");
        return vue.demanderTexte("Votre choix").strip();
    }

    // US.MR.4 : affiche uniquement les dossiers en attente (et contestés), dans l'ordre organisé
    public void afficherDossiersEnAttente(List<Medecin> dossiersEnAttente, Moderateur moderateur) {
        System.out.println();
        System.out.println("=== Dossiers en attente de vérification ===");
        for (int i = 0; i < dossiersEnAttente.size(); i++) {
            Medecin m = dossiersEnAttente.get(i);
            int nbDocs = m.getCertifications().size();
            String infoDocs = nbDocs == 0 ? "aucun document" : nbDocs + " document(s) fourni(s)";
            String etiquette = moderateur.estMedecinConteste(m) ? " [CONTESTÉ]" : "";
            System.out.println((i + 1) + ". Dr " + m.getPrenom() + " " + m.getNom()
                    + " (" + m.getEmail() + ") - " + infoDocs + etiquette);
        }
        System.out.println("0. Retour");
    }

    public void afficherListeMedecins(List<Medecin> medecins, Moderateur moderateur) {
        System.out.println();
        System.out.println("Médecins inscrits :");
        for (int i = 0; i < medecins.size(); i++) {
            Medecin m = medecins.get(i);
            String statut = moderateur.getStatutDossier(m);
            System.out.println((i + 1) + ". Dr " + m.getPrenom() + " " + m.getNom()
                    + " (" + m.getEmail() + ") - [" + statut + "]");
        }
        System.out.println("0. Annuler");
    }

    public void afficherDocumentsMedecin(Medecin medecin, List<String> documents, Moderateur moderateur) {
        System.out.println();
        System.out.println("=== Dossier de Dr " + medecin.getPrenom() + " " + medecin.getNom() + " ===");
        System.out.println("Statut : " + moderateur.getStatutDossier(medecin));
        if (moderateur.getMentionVerification(medecin) != null) {
            System.out.println("Trace : " + moderateur.getMentionVerification(medecin));
        }
        if (moderateur.getMotifRefus(medecin) != null) {
            System.out.println("Motif du refus : " + moderateur.getMotifRefus(medecin));
        }
        if (moderateur.getContestation(medecin) != null) {
            System.out.println("Contestation du médecin : " + moderateur.getContestation(medecin));
        }
        if (documents.isEmpty()) {
            System.out.println("Documents fournis : aucun");
        } else {
            System.out.println("Documents fournis :");
            for (String doc : documents) {
                System.out.println("- " + doc);
            }
        }
    }

    public String demanderDecision() {
        System.out.println();
        System.out.println("Décision :");
        System.out.println("1. Accepter le profil");
        System.out.println("2. Refuser le profil");
        System.out.println("0. Annuler");
        return vue.demanderTexte("Votre choix").strip();
    }

    // US.MR.5 : choix d'un motif de refus (prédéfini ou saisie libre)
    public String demanderMotifRefus() {
        System.out.println();
        System.out.println("Motif du refus :");
        System.out.println("1. Document illisible ou incomplet");
        System.out.println("2. Diplôme non reconnu ou invalide");
        System.out.println("3. Document manquant");
        System.out.println("4. Autre motif (saisie libre)");
        String choix = vue.demanderTexte("Votre choix").strip();
        switch (choix) {
            case "1":
                return "Document illisible ou incomplet";
            case "2":
                return "Diplôme non reconnu ou invalide";
            case "3":
                return "Document manquant";
            case "4":
                return vue.demanderTexte("Précisez le motif du refus");
            default:
                throw new IllegalArgumentException("Choix de motif invalide (1 à 4).");
        }
    }

    public String demanderTexte(String libelle) {
        return vue.demanderTexte(libelle);
    }

    public void afficherMessage(String message) {
        vue.afficherMessage(message);
    }
}
