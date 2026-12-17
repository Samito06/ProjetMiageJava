package view;

import java.util.List;

import model.rendezvous.Creneau;
import model.utilisateur.Medecin;
import model.specialite.Specialite;

/** Vue graphique des rendez-vous : listes numérotées de médecins et de rendez-vous. */
public class RendezVousView {
    private final AccueilView vue;
    private final Fenetre page;

    public RendezVousView(AccueilView vue) {
        this.vue = vue;
        this.page = vue.page;
    }

    private List<String> noms(List<Medecin> medecins) {
        return medecins.stream().map(m -> "Dr " + m.getNom() + " " + m.getPrenom()
                + " • " + libelles(m.getSpecialites())).toList();
    }

    public void afficherMedecins(List<Medecin> medecins) {
        page.titre("Médecins");
        if (medecins.isEmpty()) page.ligne("Aucun médecin trouvé.");
        noms(medecins).forEach(page::ligne);
    }

    public int choisirMedecin(List<Medecin> medecins) {
        if (medecins.isEmpty()) {
            afficherMedecins(medecins);
            return 0;
        }
        return selection("Choisir un médecin", noms(medecins));
    }

    // US.P.S.3 : la fiche d'un médecin. "prochain" est son prochain créneau libre (null s'il n'y en a pas).
    public void afficherFiche(Medecin medecin, Creneau prochain, String politique) {
        page.titre("Dr " + medecin.getNom() + " " + medecin.getPrenom());
        for (Specialite specialite : medecin.getSpecialites()) {
            String honoraires = specialite.getHonoraires() == null ? "non renseignés" : specialite.getHonoraires() + " €";
            page.ligne(specialite.getLibelle() + " - honoraires : " + honoraires);
            if (specialite.getDisponibilites().isEmpty()) {
                page.ligne("  Aucun horaire pour l'instant.");
            }
            for (Creneau horaire : specialite.getDisponibilites()) {
                page.ligne("  - " + horaire);
            }
        }
        if (medecin.getPositionCabinet() == null) {
            page.ligne("Cabinet : position non renseignée");
        } else {
            page.ligne("Cabinet : latitude " + medecin.getPositionCabinet().latitude()
                    + ", longitude " + medecin.getPositionCabinet().longitude());
        }
        page.ligne("Prochain créneau libre : " + (prochain == null ? "aucun" : prochain));
        page.ligne("Politique d'annulation : " + politique);
    }

    public int selection(String titre, List<String> elements) {
        return page.selection(titre, elements);
    }

    public List<Integer> selectionMultiple(String titre, List<String> elements) {
        return page.selectionMultiple(titre, elements);
    }

    public String[] champs(String titre, String... libelles) {
        return page.champs(titre, libelles);
    }

    public String[] consultation(Medecin medecin, String libelle) {
        page.ligne("Dr " + medecin.getPrenom() + " " + medecin.getNom() + " • " + libelle);
        for (Specialite specialite : medecin.getSpecialites()) {
            if (specialite.getLibelle().equals(libelle)) {
                page.ligne("Plages de consultation (sous réserve de disponibilité)");
                for (Creneau plage : specialite.getDisponibilites()) page.ligne(plage.toString());
            }
        }
        page.ligne("Votre médecin lira le motif pour préparer la consultation. Écrivez seulement le nécessaire.");
        return champs("Prendre rendez-vous", "Date (JJ/MM/AAAA)", "Heure (ex. 09:30)", "Motif de la consultation");
    }

    public boolean confirmer(String question) {
        return page.confirmer(question);
    }

    public void afficherMessage(String message) {
        vue.afficherMessage(message);
    }

    // "Généraliste, Cardiologue"
    private String libelles(List<Specialite> specialites) {
        if (specialites.isEmpty()) {
            return "aucune spécialité";
        }
        String texte = "";
        for (Specialite specialite : specialites) {
            if (!texte.isEmpty()) {
                texte += ", ";
            }
            texte += specialite.getLibelle();
            if (specialite.getHonoraires() != null) {
                texte += " (" + specialite.getHonoraires() + " €)"; // US.M.04
            }
        }
        return texte;
    }
}
