package view;

import java.util.Scanner;

/** Vue console : affiche les messages et recueille les saisies. */
public class AccueilView {
    private final Scanner clavier;

    public AccueilView(Scanner clavier) {
        this.clavier = clavier;
    }

    public String demanderChoix() {
        System.out.println();
        System.out.println("=== DoctoPasLibre ===");
        System.out.println("1. Creer un compte");
        System.out.println("2. Se connecter");
        System.out.println("3. Consulter les medecins");
        System.out.println("4. Prendre rendez-vous");
        System.out.println("0. Quitter");
        System.out.print("Votre choix : ");

        // Fermer l'entree termine aussi proprement l'application.
        return clavier.hasNextLine() ? clavier.nextLine().trim() : "0";
    }

    public void afficherMessage(String message) {
        System.out.println(message);
    }
}

