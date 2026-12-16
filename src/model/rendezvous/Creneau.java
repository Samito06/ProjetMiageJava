package model.rendezvous;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * Un créneau horaire précis : une date, une heure de début et une heure de fin (voir UML).
 * Exemple : "lundi 21/12/2026 de 09:00 à 09:30".
 */
public class Creneau {
    // Durée d'une consultation classique, en minutes
    public static final int DUREE_CONSULTATION = 30;

    private final LocalDateTime debut;
    private final LocalDateTime fin;

    public Creneau(LocalDateTime debut, LocalDateTime fin) {
        if (debut == null || fin == null) {
            throw new IllegalArgumentException("Le début et la fin du créneau sont obligatoires.");
        }
        if (!debut.isBefore(fin)) {
            throw new IllegalArgumentException("Le début du créneau doit être avant la fin.");
        }
        this.debut = debut;
        this.fin = fin;
    }

    // Crée un créneau de consultation (30 minutes) qui commence à cette date et cette heure
    public static Creneau consultation(LocalDate jour, LocalTime heure) {
        LocalDateTime debut = LocalDateTime.of(jour, heure);
        return new Creneau(debut, debut.plusMinutes(DUREE_CONSULTATION));
    }

    // Vrai si les deux créneaux se croisent (ex. 9h-9h30 et 9h15-9h45)
    public boolean chevauche(Creneau autre) {
        return this.debut.isBefore(autre.fin) && autre.debut.isBefore(this.fin);
    }

    // Vrai si le créneau n'a pas encore commencé
    public boolean estAVenir() {
        return debut.isAfter(LocalDateTime.now());
    }

    public LocalDateTime getDebut() {
        return debut;
    }

    public LocalDateTime getFin() {
        return fin;
    }

    // Pour l'affichage : "lundi 21/12/2026 de 09:00 à 09:30"
    @Override
    public String toString() {
        String jour = debut.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.FRENCH);
        String date = debut.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        return jour + " " + date + " de " + debut.toLocalTime() + " à " + fin.toLocalTime();
    }
}
