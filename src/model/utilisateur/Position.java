package model.utilisateur;

/** Une position géographique en degrés décimaux. */
public record Position(double latitude, double longitude) {
    public Position {
        if (!Double.isFinite(latitude) || latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("La latitude doit être comprise entre -90 et 90.");
        }
        if (!Double.isFinite(longitude) || longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("La longitude doit être comprise entre -180 et 180.");
        }
    }

    public double distanceVers(Position autre) {
        // Formule de Haversine : distance à vol d'oiseau sur la Terre.
        double ecartLatitude = Math.toRadians(autre.latitude - latitude);
        double ecartLongitude = Math.toRadians(autre.longitude - longitude);
        double sinusLatitude = Math.sin(ecartLatitude / 2);
        double sinusLongitude = Math.sin(ecartLongitude / 2);
        double a = sinusLatitude * sinusLatitude
                + Math.cos(Math.toRadians(latitude)) * Math.cos(Math.toRadians(autre.latitude))
                * sinusLongitude * sinusLongitude;
        return 2 * 6371 * Math.asin(Math.sqrt(Math.min(1, a)));
    }
}
