package controller;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.NoSuchElementException;

import model.utilisateur.Utilisateur;
import model.utilisateur.Utilisateur.Role;
import persistence.JsonStorage;
import view.AccueilView;

public class UtilisateurController {
    private final AccueilView vue;
    private final JsonStorage stockage;

    public UtilisateurController(AccueilView vue, JsonStorage stockage) {
        this.vue = vue;
        this.stockage = stockage;
    }

    public Utilisateur seConnecter() {
        try {
            String email = vue.demanderTexte("Adresse e-mail");
            char[] motDePasse = vue.demanderMotDePasse();
            try {
                return Utilisateur.seConnecter(email, motDePasse, stockage);
            } finally {
                Arrays.fill(motDePasse, '\0');
            }
        } catch (NoSuchElementException erreur) {
            vue.afficherMessage("Connexion interrompue.");
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (IOException | IllegalStateException erreur) {
            vue.afficherMessage("Connexion indisponible : " + erreur.getMessage());
        }
        return null;
    }

    public void inscrire() {
        try {
            String nom = vue.demanderTexte("Nom");
            String prenom = vue.demanderTexte("Prénom");
            LocalDate naissance = LocalDate.parse(vue.demanderTexte("Date de naissance (AAAA-MM-JJ)").strip());
            String email = vue.demanderTexte("Adresse e-mail");
            String choix = vue.demanderTexte("Rôle (1. Patient, 2. Médecin, 3. Pharmaceutique, 4. Modérateur)").strip();
            Role role;
            if (choix.equals("1")) {
                role = Role.PATIENT;
            } else if (choix.equals("2")) {
                role = Role.MEDECIN;
            } else if (choix.equals("3")) {
                role = Role.PHARMACEUTIQUE;
            } else if (choix.equals("4")) {
                role = Role.MODERATEUR;
            } else {
                throw new IllegalArgumentException(
                        "Choisis 1 pour patient, 2 pour médecin, 3 pour pharmaceutique ou 4 pour modérateur.");
            }
            char[] motDePasse = vue.demanderMotDePasse();
            try {
                Utilisateur.inscrire(nom, prenom, naissance, email, role, motDePasse, stockage);
            } finally {
                Arrays.fill(motDePasse, '\0');
            }
            vue.afficherMessage("Compte créé.");
        } catch (DateTimeParseException erreur) {
            vue.afficherMessage("Date invalide. Utilise le format AAAA-MM-JJ.");
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (NoSuchElementException erreur) {
            vue.afficherMessage("Inscription interrompue.");
        } catch (IOException | IllegalStateException erreur) {
            vue.afficherMessage("Impossible d’enregistrer le compte : " + erreur.getMessage());
        }
    }
}

