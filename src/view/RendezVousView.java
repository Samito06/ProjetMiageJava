package view;

import java.util.List;

import model.rendezvous.Creneau;
import model.rendezvous.RendezVous;
import model.utilisateur.Medecin;
import model.specialite.Specialite;

/** Vue console des rendez-vous : listes numérotées de médecins et de rendez-vous. */
public class RendezVousView {
    // On réutilise la vue d'accueil pour lire le clavier (un seul Scanner dans l'appli)
    private final AccueilView vue;

    public RendezVousView(AccueilView vue) {
        this.vue = vue;
    }

    // Affiche "1. Dr Martin Paul : Généraliste, Cardiologue"
    public void afficherMedecins(List<Medecin> medecins) {
        System.out.println();
        System.out.println("--- Médecins ---");
        if (medecins.isEmpty()) {
            System.out.println("Aucun médecin trouvé.");
            return;
        }
        for (int i = 0; i < medecins.size(); i++) {
            Medecin medecin = medecins.get(i);
            System.out.println((i + 1) + ". Dr " + medecin.getNom() + " " + medecin.getPrenom()
                    + " : " + libelles(medecin.getSpecialites()));
        }
    }

    // US.P.S.3 : la fiche d'un médecin. "prochain" est son prochain créneau libre (null s'il n'y en a pas).
    public void afficherFiche(Medecin medecin, Creneau prochain, String politique) {
        System.out.println();
        System.out.println("=== Dr " + medecin.getNom() + " " + medecin.getPrenom() + " ===");
        for (Specialite specialite : medecin.getSpecialites()) {
            String honoraires = specialite.getHonoraires() == null ? "non renseignés" : specialite.getHonoraires() + " €";
            System.out.println(specialite.getLibelle() + " - honoraires : " + honoraires);
            if (specialite.getDisponibilites().isEmpty()) {
                System.out.println("  Aucun horaire pour l'instant.");
            }
            for (Creneau horaire : specialite.getDisponibilites()) {
                System.out.println("  - " + horaire);
            }
        }
        if (medecin.getPositionCabinet() == null) {
            System.out.println("Cabinet : position non renseignée");
        } else {
            System.out.println("Cabinet : latitude " + medecin.getPositionCabinet().latitude()
                    + ", longitude " + medecin.getPositionCabinet().longitude());
        }
        System.out.println("Prochain créneau libre : " + (prochain == null ? "aucun" : prochain));
        System.out.println("Politique d'annulation : " + politique);
    }

    // Affiche une liste numérotée de textes (spécialités, etc.)
    public void afficherListe(String titre, List<String> elements) {
        System.out.println();
        System.out.println("--- " + titre + " ---");
        for (int i = 0; i < elements.size(); i++) {
            System.out.println((i + 1) + ". " + elements.get(i));
        }
    }

    public void afficherRendezVous(String titre, List<RendezVous> rendezVous) {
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

    public String demanderTexte(String libelle) {
        return vue.demanderTexte(libelle).strip();
    }

    public boolean confirmer(String question) {
        return demanderTexte(question + " (o/n)").equalsIgnoreCase("o");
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
