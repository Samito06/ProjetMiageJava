import java.io.IOException;
import java.nio.file.Path;
import java.awt.Dimension;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.JRootPane;

import controller.AccueilController;
import controller.MedecinController;
import controller.ModerateurController;
import controller.UtilisateurController;
import persistence.JsonStorage;
import persistence.ModerationStorage;
import persistence.OrdonnanceStorage;
import view.AccueilView;
import view.Fenetre;
import view.ModerateurView;

/** Point d'entree de l'application. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame cadre = new JFrame("DoctoPasLibre");
            cadre.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            cadre.setSize(1020, 790);
            cadre.setMinimumSize(new Dimension(710, 520));
            cadre.setLocationRelativeTo(null);
            cadre.setVisible(true);
            JRootPane racine = cadre.getRootPane();
            new Thread(() -> {
                try {
                    demarrer(racine);
                } finally {
                    SwingUtilities.invokeLater(cadre::dispose);
                }
            }, "controleurs").start();
        });
    }

    static void demarrer(JRootPane racine) {
        AccueilView vue = new AccueilView(new Fenetre(racine));
        try {
            new OrdonnanceStorage(Path.of("data/json/ordonnances.json")).charger();
        } catch (IOException | RuntimeException erreur) {
            vue.afficherMessage("Impossible de charger les ordonnances : " + erreur.getMessage());
        }
        JsonStorage stockage = new JsonStorage(Path.of("data/json/utilisateurs.json"));
        UtilisateurController utilisateurs = new UtilisateurController(vue, stockage);
        MedecinController medecins = new MedecinController(vue, stockage);
        ModerationStorage stockageModeration = new ModerationStorage(Path.of("data/moderation/decisions.txt"));
        ModerateurController moderateurs = new ModerateurController(
                new ModerateurView(vue), stockage, stockageModeration, utilisateurs);
        AccueilController controleur = new AccueilController(vue, utilisateurs, medecins, moderateurs);
        controleur.demarrer();
    }
}
