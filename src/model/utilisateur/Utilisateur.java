package model.utilisateur;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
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
    private final EnumSet<Consentement> consentements = EnumSet.noneOf(Consentement.class);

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

    public List<Consentement> consentementsProposes() {
        List<Consentement> proposes = new ArrayList<>();
        if (this instanceof PatientSantePlus) {
            proposes.add(Consentement.PARTAGE_HISTORIQUE);
            proposes.add(Consentement.RESERVATION_AUTOMATIQUE);
            proposes.add(Consentement.PAIEMENT_AUTOMATIQUE);
        }
        if (this instanceof Patient) {
            proposes.add(Consentement.RAPPELS_EMAIL);
        }
        proposes.add(Consentement.STATISTIQUES_UTILISATION);
        return proposes;
    }

    public boolean aConsenti(Consentement consentement) {
        return consentements.contains(consentement);
    }

    public void chargerConsentements(List<Consentement> consentementsEnregistres) {
        consentements.clear();
        consentements.addAll(consentementsEnregistres);
    }

    protected void transmettreConsentements(Utilisateur autreCompte) {
        autreCompte.consentements.addAll(consentements);
    }

    public void modifierConsentement(Consentement consentement, boolean accepte, JsonStorage stockage)
            throws IOException {
        if (!consentementsProposes().contains(consentement)) {
            throw new IllegalArgumentException("Ce consentement n’est pas proposé pour ce compte.");
        }
        stockage.enregistrerConsentement(id, consentement, accepte);
        if (accepte) {
            consentements.add(consentement);
        } else {
            consentements.remove(consentement);
        }
    }

    public String consulterDonneesPersonnelles() {
        StringBuilder donnees = new StringBuilder("Données personnelles\n");
        donnees.append("Identifiant : ").append(id).append('\n');
        donnees.append("Nom : ").append(nom).append('\n');
        donnees.append("Prénom : ").append(prenom).append('\n');
        donnees.append("Date de naissance : ").append(dateNaissance).append('\n');
        donnees.append("Adresse e-mail : ").append(email).append('\n');
        donnees.append("Type de compte : ").append(getClass().getSimpleName()).append('\n');
        donnees.append("\nConsentements\n");
        List<Consentement> proposes = consentementsProposes();
        for (Consentement consentement : Consentement.values()) {
            if (proposes.contains(consentement) || aConsenti(consentement)) {
                donnees.append("- ").append(consentement.getDescription()).append(" : ")
                        .append(aConsenti(consentement) ? "oui" : "non").append('\n');
            }
        }
        return donnees.toString();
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

