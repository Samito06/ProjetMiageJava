package model.utilisateur;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

import persistence.JsonStorage;
import persistence.JsonStorage.CompteEnregistre;

public abstract class Utilisateur {
    public enum Role {
        PATIENT,
        MEDECIN,
        PHARMACEUTIQUE,
        MODERATEUR
    }

    private final UUID id;
    private String nom;
    private String prenom;
    private LocalDate dateNaissance;
    private String email;

    protected Utilisateur(UUID id, String nom, String prenom, LocalDate dateNaissance, String email) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.dateNaissance = dateNaissance;
        this.email = email;
    }

    // On appelle cette méthode avant d'avoir un objet Utilisateur.
    public static void inscrire(String nom, String prenom, LocalDate naissance, String email,
                                Role role, char[] motDePasse, JsonStorage stockage) throws IOException {
        nom = nom.strip();
        prenom = prenom.strip();
        email = email.strip().toLowerCase(Locale.ROOT);

        verifierProfil(nom, prenom, naissance, email);
        if (motDePasse.length < 8) {
            throw new IllegalArgumentException("Choisis un mot de passe d’au moins 8 caractères.");
        }

        UUID id = UUID.randomUUID();
        Utilisateur compte;
        if (role == Role.PATIENT) {
            compte = new Patient(id, nom, prenom, naissance, email);
        } else if (role == Role.MEDECIN) {
            compte = new Medecin(id, nom, prenom, naissance, email);
        } else if (role == Role.PHARMACEUTIQUE) {
            compte = new Pharmaceutique(id, nom, prenom, naissance, email);
        } else if (role == Role.MODERATEUR) {
            compte = new Moderateur(id, nom, prenom, naissance, email);
        } else {
            throw new IllegalArgumentException("Choisis un rôle valide.");
        }

        String empreinte = EmpreinteMotDePasse.calculer(motDePasse);
        stockage.ajouterCompte(compte, role.name(), empreinte);
    }

    public void modifierProfil(String nom, String prenom, LocalDate naissance, String email,
                               JsonStorage stockage) throws IOException {
        nom = nom.strip();
        prenom = prenom.strip();
        email = email.strip().toLowerCase(Locale.ROOT);
        verifierProfil(nom, prenom, naissance, email);

        // On met à jour l'objet connecté une fois la sauvegarde réussie.
        stockage.enregistrerProfil(id, nom, prenom, naissance, email);
        this.nom = nom;
        this.prenom = prenom;
        this.dateNaissance = naissance;
        this.email = email;
    }

    public void supprimerCompte(char[] motDePasse, JsonStorage stockage) throws IOException {
        CompteEnregistre compte = stockage.chercherCompte(email);
        if (compte == null || !id.equals(compte.utilisateur().getId())
                || !EmpreinteMotDePasse.verifier(motDePasse, compte.empreinte())) {
            throw new IllegalArgumentException("La suppression a été refusée. Vérifie ton mot de passe.");
        }
        stockage.supprimerCompte(id, compte.empreinte());
    }

    private static void verifierProfil(String nom, String prenom, LocalDate naissance, String email) {
        if (nom.isEmpty() || prenom.isEmpty()) {
            throw new IllegalArgumentException("Le nom et le prénom sont obligatoires.");
        }
        if (!naissance.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La date de naissance doit être dans le passé.");
        }
        // Format de base : un texte, une arobase et un domaine avec un point.
        if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new IllegalArgumentException("L’adresse e-mail est invalide.");
        }
    }

    public static Utilisateur seConnecter(String email, char[] motDePasse, JsonStorage stockage)
            throws IOException {
        CompteEnregistre compte = stockage.chercherCompte(email.strip());
        if (compte == null || !EmpreinteMotDePasse.verifier(motDePasse, compte.empreinte())) {
            throw new IllegalArgumentException("Adresse e-mail ou mot de passe incorrect.");
        }
        return compte.utilisateur();
    }

    public UUID getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public LocalDate getDateNaissance() {
        return dateNaissance;
    }

    public String getEmail() {
        return email;
    }
}

