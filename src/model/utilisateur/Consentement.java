package model.utilisateur;

/**
 * US.P.S+.2 : les consentements que le patient santé+ peut donner ou retirer (RGPD).
 * Une "enum" est une liste fixe de valeurs possibles : on ne peut pas en inventer d'autres.
 */
public enum Consentement {
    PARTAGE_HISTORIQUE("Partager mon historique avec les médecins de mon parcours de santé"),
    RESERVATION_AUTOMATIQUE("Utiliser mes disponibilités pour la réservation semi-automatique"),
    PAIEMENT_AUTOMATIQUE("Prélever automatiquement le reste à charge sur mon compte"),
    RAPPELS_EMAIL("Recevoir les rappels de rendez-vous par e-mail");

    // Le texte affiché au patient pour chaque consentement
    private final String description;

    Consentement(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
