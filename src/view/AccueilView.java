package view;

import java.io.Console;
import java.util.NoSuchElementException;
import java.util.Scanner;

/** Vue console : affiche les messages et recueille les saisies. */
public class AccueilView {
    private final Scanner clavier;
    private final Console console = System.console();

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
        try {
            return demanderTexte("Votre choix").strip();
        } catch (NoSuchElementException erreur) {
            return "0";
        }
    }

    public String demanderTexte(String libelle) {
        String saisie;
        if (console != null) {
            saisie = console.readLine("%s : ", libelle);
        } else {
            System.out.print(libelle + " : ");
            saisie = clavier.hasNextLine() ? clavier.nextLine() : null;
        }
        if (saisie == null) {
            throw new NoSuchElementException();
        }
        return saisie;
    }

    public char[] demanderMotDePasse() {
        if (console == null) {
            return demanderTexte("Mot de passe (saisie visible)").toCharArray();
        }
        char[] saisie = console.readPassword("Mot de passe : ");
        if (saisie == null) {
            throw new NoSuchElementException();
        }
        return saisie;
    }

    public void afficherMessage(String message) {
        System.out.println(message);
    }
}

