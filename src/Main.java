import java.util.Scanner;

import controller.AccueilController;
import view.AccueilView;

/** Point d'entree de l'application. */
public class Main {
    public static void main(String[] args) {
        // On cree les composants puis on confie le deroulement au controleur.
        try (Scanner clavier = new Scanner(System.in)) {
            AccueilView vue = new AccueilView(clavier);
            AccueilController controleur = new AccueilController(vue);
            controleur.demarrer();
        }
    }
}
