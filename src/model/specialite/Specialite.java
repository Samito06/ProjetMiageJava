package model.specialite;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import model.utilisateur.Disponibilite;

/** Spécialité pour laquelle un médecin est référencé. Chaque médecin possède ses propres instances. */
public class Specialite {
    private static final List<String> libellesDisponibles = List.of(
            "Généraliste",
            "Cardiologue",
            "Dermatologue",
            "Kinésithérapeute",
            "Chirurgien orthopédique",
            "Chirurgien cardiaque");

    private final String libelle;
    private final List<Disponibilite> disponibilites = new ArrayList<>();

    public Specialite(String libelle) {
        if (!libellesDisponibles.contains(libelle)) {
            throw new IllegalArgumentException("Spécialité inconnue : " + libelle);
        }
        this.libelle = libelle;
    }

    public static List<String> listerLibelles() {
        return libellesDisponibles;
    }

    /** Crée la spécialité qui correspond au libellé, avec sa sous-classe si elle en a une. */
    public static Specialite creer(String libelle) {
        return switch (libelle) {
            case "Cardiologue" -> new Cardiologue();
            case "Dermatologue" -> new Dermatologue();
            case "Kinésithérapeute" -> new Kinesitherapeute();
            default -> new Specialite(libelle);
        };
    }

    public String getLibelle() {
        return libelle;
    }

    // US.M.03 : passer par Medecin.ajouterDisponibilite, qui vérifie les chevauchements entre spécialités.
    public void ajouterDisponibilite(Disponibilite disponibilite) {
        disponibilites.add(disponibilite);
    }

    public List<Disponibilite> getDisponibilites() {
        return Collections.unmodifiableList(disponibilites);
    }
}
