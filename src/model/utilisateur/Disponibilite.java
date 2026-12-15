package model.utilisateur;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * US.P.S+.5 : une disponibilité du patient santé+.
 * Exemple : "lundi de 09:00 à 12:00".
 * Elle servira plus tard à la réservation semi-automatique.
 */
public class Disponibilite {
    // "final" : une fois créée, une disponibilité ne change plus (on la supprime et on en recrée une)
    private final DayOfWeek jour;
    private final LocalTime debut;
    private final LocalTime fin;

    public Disponibilite(DayOfWeek jour, LocalTime debut, LocalTime fin) {
        // On vérifie tout AVANT de créer l'objet
        if (jour == null || debut == null || fin == null) {
            throw new IllegalArgumentException("Le jour, l'heure de début et l'heure de fin sont obligatoires.");
        }
        if (!debut.isBefore(fin)) {
            throw new IllegalArgumentException("L'heure de début doit être avant l'heure de fin.");
        }
        this.jour = jour;
        this.debut = debut;
        this.fin = fin;
    }

    // Vrai si les deux disponibilités se chevauchent (même jour et horaires qui se croisent)
    // Exemple : lundi 9h-12h et lundi 11h-14h se chevauchent, lundi 9h-12h et lundi 12h-14h non.
    public boolean chevauche(Disponibilite autre) {
        if (this.jour != autre.jour) {
            return false;
        }
        return this.debut.isBefore(autre.fin) && autre.debut.isBefore(this.fin);
    }

    public DayOfWeek getJour() {
        return jour;
    }

    public LocalTime getDebut() {
        return debut;
    }

    public LocalTime getFin() {
        return fin;
    }

    // Pour l'affichage : "lundi de 09:00 à 12:00"
    @Override
    public String toString() {
        String nomJour = jour.getDisplayName(TextStyle.FULL, Locale.FRENCH);
        return nomJour + " de " + debut + " à " + fin;
    }
}
