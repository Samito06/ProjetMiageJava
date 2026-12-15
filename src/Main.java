import java.nio.file.Path;
import java.util.Scanner;

import controller.AccueilController;
import controller.MedecinController;
import controller.UtilisateurController;
import persistence.JsonStorage;
import view.AccueilView;

/** Point d'entree de l'application. */
public class Main {
    public static void main(String[] args) {
        // On cree les composants puis on confie le deroulement au controleur.
        try (Scanner clavier = new Scanner(System.in)) {
            AccueilView vue = new AccueilView(clavier);
            JsonStorage stockage = new JsonStorage(Path.of("data/json/utilisateurs.json"));
            UtilisateurController utilisateurs = new UtilisateurController(vue, stockage);
            MedecinController medecins = new MedecinController(vue, stockage);
            AccueilController controleur = new AccueilController(vue, utilisateurs, medecins);
            controleur.demarrer();
        }
    }
}
