package model.specialite;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import model.rendezvous.Creneau;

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
    private final List<Creneau> disponibilites = new ArrayList<>();
    private BigDecimal honoraires;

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
    public void ajouterDisponibilite(Creneau disponibilite) {
        disponibilites.add(disponibilite);
    }

    public List<Creneau> getDisponibilites() {
        return Collections.unmodifiableList(disponibilites);
    }

    // US.M.04 : honoraires de la consultation pour cette spécialité (null tant qu'ils ne sont pas définis).
    public void definirHonoraires(BigDecimal montant) {
        if (montant == null || montant.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Les honoraires doivent être positifs.");
        }
        honoraires = montant;
    }

    public BigDecimal getHonoraires() {
        return honoraires;
    }
}
