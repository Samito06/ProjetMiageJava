import java.io.IOException;
import java.nio.file.Path;
import java.util.Scanner;

import controller.AccueilController;
import controller.MedecinController;
import controller.ModerateurController;
import controller.UtilisateurController;
import persistence.JsonStorage;
import persistence.ModerationStorage;
import persistence.OrdonnanceStorage;
import view.AccueilView;
import view.ModerateurView;

/** Point d'entree de l'application. */
public class Main {
    public static void main(String[] args) {
        // On cree les composants puis on confie le deroulement au controleur.
        try (Scanner clavier = new Scanner(System.in)) {
            AccueilView vue = new AccueilView(clavier);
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
}
