package model.utilisateur;

/**
 * Les consentements facultatifs proposés selon le type de compte.
 * Une "enum" est une liste fixe de valeurs possibles : on ne peut pas en inventer d'autres.
 */
public enum Consentement {
    PARTAGE_HISTORIQUE("Partager mon historique avec les médecins de mon parcours de santé"),
    RESERVATION_AUTOMATIQUE("Utiliser mes disponibilités pour la réservation semi-automatique"),
    PAIEMENT_AUTOMATIQUE("Prélever automatiquement le reste à charge sur mon compte"),
    RAPPELS_EMAIL("Recevoir les rappels de rendez-vous par e-mail"),
    STATISTIQUES_UTILISATION("Autoriser l’utilisation de mes données pour les statistiques de la plateforme");

    // Le texte affiché au patient pour chaque consentement
    private final String description;

    Consentement(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
