package view;

import java.util.List;

import model.utilisateur.Medecin;
import model.utilisateur.Moderateur;

/** Vue graphique de l'espace modérateur : affiche les menus, médecins et documents. */
public class ModerateurView {
    private final AccueilView vue;
    private final Fenetre page;

    public ModerateurView(AccueilView vue) {
        this.vue = vue;
        this.page = vue.page;
    }

    public String demanderChoix(Moderateur moderateur) {
        page.menu("Espace modérateur", "Bienvenue " + moderateur.getPrenom() + " " + moderateur.getNom() + " !");
        page.action("1", "Vérifier les documents d'un médecin");
        page.action("2", "Valider ou refuser le profil d'un médecin");
        page.action("3", "Consulter les dossiers en attente");
        page.action("4", "Configuration du compte");
        page.action("0", "Se déconnecter");
        return page.choisir();
    }

    // US.MR.4 : affiche uniquement les dossiers en attente (et contestés), dans l'ordre organisé
    public void afficherDossiersEnAttente(List<Medecin> dossiersEnAttente, Moderateur moderateur) {
        page.titre("Dossiers en attente de vérification");
        for (int i = 0; i < dossiersEnAttente.size(); i++) {
            Medecin m = dossiersEnAttente.get(i);
            int nbDocs = m.getCertifications().size();
            String infoDocs = nbDocs == 0 ? "aucun document" : nbDocs + " document(s) fourni(s)";
            String etiquette = moderateur.estMedecinConteste(m) ? " [CONTESTÉ]" : "";
            page.action(String.valueOf(i + 1), "Dr " + m.getPrenom() + " " + m.getNom()
                    + " (" + m.getEmail() + ") - " + infoDocs + etiquette);
        }
        page.action("0", "Retour");
    }

    public void afficherListeMedecins(List<Medecin> medecins, Moderateur moderateur) {
        page.ligne("Médecins inscrits :");
        for (int i = 0; i < medecins.size(); i++) {
            Medecin m = medecins.get(i);
            String statut = moderateur.getStatutDossier(m);
            page.action(String.valueOf(i + 1), "Dr " + m.getPrenom() + " " + m.getNom()
                    + " (" + m.getEmail() + ") - [" + statut + "]");
        }
        page.action("0", "Annuler");
    }

    public void afficherDocumentsMedecin(Medecin medecin, List<String> documents, Moderateur moderateur) {
        page.titre("Dossier de Dr " + medecin.getPrenom() + " " + medecin.getNom());
        page.ligne("Statut : " + moderateur.getStatutDossier(medecin));
        if (moderateur.getMentionVerification(medecin) != null) {
            page.ligne("Trace : " + moderateur.getMentionVerification(medecin));
        }
        if (moderateur.getMotifRefus(medecin) != null) {
            page.ligne("Motif du refus : " + moderateur.getMotifRefus(medecin));
        }
        if (moderateur.getContestation(medecin) != null) {
            page.ligne("Contestation du médecin : " + moderateur.getContestation(medecin));
        }
        if (documents.isEmpty()) {
            page.ligne("Documents fournis : aucun");
        } else {
            page.ligne("Documents fournis :");
            for (String doc : documents) {
                page.ligne("- " + doc);
            }
        }
    }

    public String demanderDecision() {
        page.ligne("Décision");
        page.action("1", "Accepter le profil");
        page.action("2", "Refuser le profil");
        page.action("0", "Annuler");
        return page.choisir();
    }

    // US.MR.5 : choix d'un motif de refus (prédéfini ou saisie libre)
    public String demanderMotifRefus() {
        page.titre("Motif du refus");
        page.action("1", "Document illisible ou incomplet");
        page.action("2", "Diplôme non reconnu ou invalide");
        page.action("3", "Document manquant");
        page.action("4", "Autre motif (saisie libre)");
        String choix = page.choisir();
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

    public int selection() {
        return Integer.parseInt(page.choisir());
    }

    public void afficherMessage(String message) {
        vue.afficherMessage(message);
    }
}
