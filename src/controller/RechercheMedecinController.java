package controller;

import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import model.rendezvous.Creneau;
import model.rendezvous.RendezVous;
import model.specialite.Specialite;
import model.utilisateur.Medecin;
import model.utilisateur.Patient;
import model.utilisateur.Position;
import persistence.JsonStorage;
import persistence.RendezVousStorage;
import view.RendezVousView;

/**
 * Recherche de médecins dans l'espace patient :
 * US.P.S.3 (fiche d'un médecin) et US.P.S+.4 (recherche avancée, santé+).
 */
public class RechercheMedecinController {
    private final RendezVousView vue;
    private final JsonStorage comptes;
    private final RendezVousStorage stockage;
    private final RendezVousController rendezVousController;

    // Un médecin trouvé, avec sa distance en km (null si on n'a pas cherché par distance)
    private record Resultat(Medecin medecin, Double distance, String specialite, Creneau creneau) {
    }

    public RechercheMedecinController(RendezVousView vue, JsonStorage comptes, RendezVousStorage stockage,
                                      RendezVousController rendezVousController) {
        this.vue = vue;
        this.comptes = comptes;
        this.stockage = stockage;
        this.rendezVousController = rendezVousController;
    }

    // ===== US.P.S.3 : fiche d'un médecin =====
    public void consulterFiche() {
        String specialite = rendezVousController.choisirSpecialite();
        if (specialite == null) {
            return;
        }
        List<Medecin> medecins = rendezVousController.medecinsDeLaSpecialite(specialite);
        int numero = vue.choisirMedecin(medecins);
        if (numero != 0) {
            afficherFiche(medecins.get(numero - 1));
        }
    }

    private void afficherFiche(Medecin medecin) {
        try {
            Creneau prochain = medecin.premierCreneauLibre(stockage.lireTous());
            vue.afficherFiche(medecin, prochain, RendezVousController.POLITIQUE_PAR_DEFAUT.getDescription());
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible de lire les rendez-vous : " + erreur.getMessage());
        }
    }

    // ===== US.P.S+.4 : recherche avancée (santé+) =====
    // Pour la distance, on réutilise Position.distanceVers de Yoann (US.U.NI.4).
    public void rechercheAvancee(Patient patient) {
        // 1. Les filtres (vide = pas de filtre)
        List<Integer> numeros = vue.selectionMultiple("Spécialités", Specialite.listerLibelles());
        if (numeros.isEmpty()) {
            throw new IllegalArgumentException("Choisissez au moins une spécialité.");
        }
        List<DayOfWeek> jours = new ArrayList<>();
        for (int jour : vue.selectionMultiple("Jours souhaités (aucune sélection = tous)",
                List.of("Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi", "Dimanche"))) {
            jours.add(DayOfWeek.of(jour));
        }
        String[] filtres = vue.champs("Filtres facultatifs", "Heure de début", "Heure de fin", "Distance maximum en km");
        LocalTime heureMin = lireHeureOuVide(filtres[0].strip());
        LocalTime heureMax = lireHeureOuVide(filtres[1].strip());
        if (heureMin != null && heureMax != null && !heureMin.isBefore(heureMax)) {
            throw new IllegalArgumentException("L'heure de début doit être avant l'heure de fin.");
        }
        Position maPosition = null;
        double rayon = 0;
        String distanceMax = filtres[2].strip();
        if (!distanceMax.isEmpty()) {
            rayon = lireRayon(distanceMax);
            maPosition = demanderPosition();
        }

        // 2. On cherche le premier créneau qui respecte les filtres, pour chaque médecin et chaque spécialité
        try {
            List<RendezVous> tousLesRdv = stockage.lireTous();
            List<Resultat> resultats = new ArrayList<>();
            for (Medecin medecin : comptes.listerMedecins()) {
                Double distance = null;
                if (maPosition != null) {
                    if (medecin.getPositionCabinet() == null) {
                        continue; // on ne sait pas où est son cabinet
                    }
                    distance = maPosition.distanceVers(medecin.getPositionCabinet());
                    if (distance > rayon) {
                        continue; // trop loin
                    }
                }
                for (Specialite specialite : medecin.getSpecialites()) {
                    int numero = Specialite.listerLibelles().indexOf(specialite.getLibelle()) + 1;
                    if (!numeros.contains(numero)) {
                        continue;
                    }
                    Creneau creneau = chercherCreneau(medecin, specialite, jours, heureMin, heureMax, tousLesRdv, patient);
                    if (creneau != null) {
                        resultats.add(new Resultat(medecin, distance, specialite.getLibelle(), creneau));
                    }
                }
            }
            // Le créneau le plus tôt en premier
            resultats.sort((a, b) -> a.creneau().getDebut().compareTo(b.creneau().getDebut()));
            choisirDansLesResultats(resultats);
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible de lire la liste des médecins : " + erreur.getMessage());
        }
    }

    // Le premier créneau de 30 minutes libre qui respecte les filtres, ou null s'il n'y en a pas
    private Creneau chercherCreneau(Medecin medecin, Specialite specialite, List<DayOfWeek> jours,
                                    LocalTime heureMin, LocalTime heureMax,
                                    List<RendezVous> tousLesRdv, Patient patient) {
        Creneau premier = null;
        for (Creneau horaire : specialite.getDisponibilites()) {
            // On découpe l'horaire du médecin en créneaux de 30 minutes
            Creneau creneau = new Creneau(horaire.getDebut(), horaire.getDebut().plusMinutes(Creneau.DUREE_CONSULTATION));
            while (!creneau.getFin().isAfter(horaire.getFin())) {
                boolean bonJour = jours.isEmpty() || jours.contains(creneau.getDebut().getDayOfWeek());
                boolean bonneHeure = (heureMin == null || !creneau.getDebut().toLocalTime().isBefore(heureMin))
                        && (heureMax == null || !creneau.getFin().toLocalTime().isAfter(heureMax));
                boolean plusTot = premier == null || creneau.getDebut().isBefore(premier.getDebut());
                if (bonJour && bonneHeure && plusTot && creneau.estAVenir()
                        && estLibre(creneau, medecin, patient, tousLesRdv)) {
                    premier = creneau;
                }
                creneau = new Creneau(creneau.getFin(), creneau.getFin().plusMinutes(Creneau.DUREE_CONSULTATION));
            }
        }
        return premier;
    }

    // Vrai si ni le médecin ni le patient n'ont déjà un rendez-vous à ce moment-là
    private boolean estLibre(Creneau creneau, Medecin medecin, Patient patient, List<RendezVous> tousLesRdv) {
        for (RendezVous rdv : tousLesRdv) {
            boolean concerne = rdv.getIdMedecin().equals(medecin.getId()) || rdv.getIdPatient().equals(patient.getId());
            if (concerne && rdv.occupe(creneau)) {
                return false;
            }
        }
        return true;
    }

    // ----- Petites méthodes d'aide -----

    // Affiche les médecins trouvés, puis le patient peut ouvrir la fiche de l'un d'eux (US.P.S.3)
    private void choisirDansLesResultats(List<Resultat> resultats) {
        if (resultats.isEmpty()) {
            vue.afficherMessage("Aucun médecin disponible avec ces critères.");
            return;
        }
        List<String> lignes = new ArrayList<>();
        for (Resultat resultat : resultats) {
            String ligne = "Dr " + resultat.medecin().getNom() + " " + resultat.medecin().getPrenom()
                    + " (" + resultat.specialite() + ")";
            if (resultat.distance() != null) {
                ligne += " à " + String.format(Locale.FRANCE, "%.1f", resultat.distance()) + " km";
            }
            lignes.add(ligne + " - prochain créneau : " + resultat.creneau());
        }
        int numero = vue.selection("Résultats de la recherche", lignes);
        if (numero != 0) {
            afficherFiche(resultats.get(numero - 1).medecin());
        }
    }

    // La position est donnée en degrés, par exemple 43,6045 et 1,4440 pour Toulouse
    private Position demanderPosition() {
        vue.afficherMessage("Votre position sert seulement à calculer la distance des cabinets, elle n'est pas gardée.");
        String[] valeurs = vue.champs("Ma position", "Latitude (ex. 43,6045)", "Longitude (ex. 1,4440)");
        double latitude = lireDecimal(valeurs[0]);
        double longitude = lireDecimal(valeurs[1]);
        return new Position(latitude, longitude); // le constructeur vérifie les valeurs
    }

    private double lireRayon(String saisie) {
        double rayon = lireDecimal(saisie);
        if (!Double.isFinite(rayon) || rayon <= 0) {
            throw new IllegalArgumentException("La distance doit être un nombre positif.");
        }
        return rayon;
    }

    // Accepte "1.5" et "1,5"
    private double lireDecimal(String saisie) {
        try {
            return Double.parseDouble(saisie.replace(",", "."));
        } catch (NumberFormatException erreur) {
            throw new IllegalArgumentException("Merci d'entrer un nombre.");
        }
    }

    private LocalTime lireHeureOuVide(String saisie) {
        if (saisie.isEmpty()) {
            return null;
        }
        return PatientController.lireHeure(saisie);
    }
}
