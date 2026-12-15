package model.utilisateur;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import model.specialite.Specialite;

public class Medecin extends Utilisateur {
    private final List<Specialite> specialites = new ArrayList<>();
    private final List<String> certifications = new ArrayList<>();

    public Medecin(UUID id, String nom, String prenom, LocalDate dateNaissance, String email) {
        super(id, nom, prenom, dateNaissance, email);
    }

    // US.M.01 : définir les spécialités pour lesquelles le médecin est référencé.
    public void ajouterSpecialite(Specialite specialite) {
        if (specialite == null) {
            throw new IllegalArgumentException("Choisis une spécialité.");
        }
        for (Specialite existante : specialites) {
            if (existante.getLibelle().equals(specialite.getLibelle())) {
                throw new IllegalArgumentException("Tu es déjà référencé comme " + specialite.getLibelle() + ".");
            }
        }
        specialites.add(specialite);
    }

    public void supprimerSpecialite(Specialite specialite) {
        if (!specialites.remove(specialite)) {
            throw new IllegalArgumentException("Tu n'es pas référencé dans cette spécialité.");
        }
    }

    public List<Specialite> getSpecialites() {
        return Collections.unmodifiableList(specialites);
    }

    // US.M.06 : diplômes et certifications fournis pour la vérification par la modération.
    public void fournirCertifications(List<String> documents) {
        for (String document : documents) {
            if (document == null || document.isBlank() || certifications.contains(document)) {
                throw new IllegalArgumentException("Document vide ou déjà fourni.");
            }
        }
        certifications.addAll(documents);
    }

    public List<String> getCertifications() {
        return Collections.unmodifiableList(certifications);
    }

    // US.M.03 : horaires de disponibilité par spécialité, sans chevauchement entre deux spécialités.
    public void ajouterDisponibilite(Specialite specialite, Disponibilite nouvelle) {
        if (!specialites.contains(specialite)) {
            throw new IllegalArgumentException("Tu n'es pas référencé dans cette spécialité.");
        }
        for (Specialite s : specialites) {
            for (Disponibilite d : s.getDisponibilites()) {
                if (d.chevauche(nouvelle)) {
                    throw new IllegalArgumentException("Chevauche " + d + " (" + s.getLibelle() + ").");
                }
            }
        }
        specialite.ajouterDisponibilite(nouvelle);
    }
}
