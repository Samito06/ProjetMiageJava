package controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import model.medical.Ordonnance;
import model.rendezvous.Creneau;
import model.rendezvous.RendezVous;
import model.rendezvous.StatutRdv;
import model.specialite.Specialite;
import model.utilisateur.Medecin;
import model.utilisateur.Position;
import persistence.BaseMedicaments;
import persistence.JsonStorage;
import persistence.ModerationStorage;
import persistence.ModerationStorage.DecisionEnregistree;
import persistence.OrdonnanceStorage;
import persistence.RendezVousStorage;
import view.AccueilView;

/** Actions de l'espace médecin. */
public class MedecinController {
    private final AccueilView vue;
    private final JsonStorage stockage;
    private final RendezVousStorage rendezVous = new RendezVousStorage(Path.of("data/rendezvous/rendezvous.txt"));
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final OrdonnanceStorage ordonnances = new OrdonnanceStorage(Path.of("data/json/ordonnances.json"));
    private final ModerationStorage moderation = new ModerationStorage(Path.of("data/moderation/decisions.txt"));

    public MedecinController(AccueilView vue, JsonStorage stockage) {
        this.vue = vue;
        this.stockage = stockage;
    }

    private record ResultatRecherche(Medecin medecin, double distance, Creneau creneau) {
    }

    public void consulterSpecialites() {
        vue.afficherCatalogueSpecialites(Specialite.listerLibelles());
    }

    public void consulterFicheMedecin() {
        try {
            List<Medecin> medecins = stockage.listerMedecins();
            if (medecins.isEmpty()) {
                vue.afficherMessage("Aucun médecin inscrit.");
                return;
            }

            List<String> noms = new ArrayList<>();
            for (Medecin medecin : medecins) {
                noms.add("Dr " + medecin.getPrenom() + " " + medecin.getNom());
            }
            int numero = choisir("Médecins inscrits", noms);
            if (numero < 0) {
                return;
            }

            Medecin medecin = medecins.get(numero);
            List<RendezVous> rendezVousMedecin = rendezVous.lirePourMedecin(medecin.getId());
            vue.afficherEnteteFicheMedecin(medecin);
            for (Specialite specialite : medecin.getSpecialites()) {
                Creneau prochain = medecin.premierCreneauLibre(rendezVousMedecin, specialite);
                vue.afficherSpecialiteFiche(specialite, prochain);
            }
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible de consulter la fiche du médecin : " + erreur.getMessage());
        }
    }

    public void consulterMedecinsProches() {
        try {
            Position depart = demanderPosition("de recherche");
            double rayon = demanderNombre("Rayon de recherche en kilomètres");
            if (!Double.isFinite(rayon) || rayon <= 0) {
                throw new IllegalArgumentException("Le rayon doit être un nombre positif.");
            }

            List<ResultatRecherche> resultats = new ArrayList<>();
            List<RendezVous> tousLesRendezVous = rendezVous.lireTous();
            for (Medecin medecin : stockage.listerMedecins()) {
                Position cabinet = medecin.getPositionCabinet();
                if (cabinet == null) {
                    continue;
                }
                double distance = depart.distanceVers(cabinet);
                if (distance <= rayon) {
                    Creneau creneau = medecin.premierCreneauLibre(tousLesRendezVous);
                    if (creneau != null) {
                        resultats.add(new ResultatRecherche(medecin, distance, creneau));
                    }
                }
            }

            if (resultats.isEmpty()) {
                vue.afficherMessage("Aucun médecin disponible dans ce rayon.");
                return;
            }
            resultats.sort(Comparator.comparingDouble(ResultatRecherche::distance));
            for (ResultatRecherche resultat : resultats) {
                vue.afficherMedecinProche(resultat.medecin(), resultat.distance(), resultat.creneau());
            }
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (NoSuchElementException erreur) {
            vue.afficherMessage("Recherche interrompue.");
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible de consulter les médecins : " + erreur.getMessage());
        }
    }

    public void definirPositionCabinet(Medecin medecin) {
        try {
            String adresse = vue.demanderTexte("Adresse du cabinet"); // US.M.18
            if (adresse.isBlank()) {
                throw new IllegalArgumentException("L'adresse du cabinet est obligatoire.");
            }
            Position nouvellePosition = demanderPosition("du cabinet");
            Position anciennePosition = medecin.getPositionCabinet();
            String ancienneAdresse = medecin.getAdresseCabinet();
            medecin.definirPositionCabinet(nouvellePosition);
            medecin.renseignerAdresseCabinet(adresse);
            if (sauvegarder(medecin)) {
                vue.afficherMessage("Adresse et position du cabinet enregistrées.");
            } else {
                medecin.definirPositionCabinet(anciennePosition);
                medecin.renseignerAdresseCabinet(ancienneAdresse);
            }
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (NoSuchElementException erreur) {
            vue.afficherMessage("Saisie de la position interrompue.");
        }
    }

    private Position demanderPosition(String contexte) {
        double latitude = demanderNombre("Latitude " + contexte);
        double longitude = demanderNombre("Longitude " + contexte);
        return new Position(latitude, longitude);
    }

    private double demanderNombre(String libelle) {
        String saisie = vue.demanderTexte(libelle).strip().replace(',', '.');
        try {
            return Double.parseDouble(saisie);
        } catch (NumberFormatException erreur) {
            throw new IllegalArgumentException("Saisis un nombre pour « " + libelle + " ».");
        }
    }

    // US.M.01 : définir les spécialités pour lesquelles le médecin est référencé.
    public void gererSpecialites(Medecin medecin) {
        String choix = vue.demanderChoixSpecialites(medecin.getSpecialites());
        while (!choix.equals("0")) {
            switch (choix) {
                case "1":
                    ajouterSpecialite(medecin);
                    break;
                case "2":
                    supprimerSpecialite(medecin);
                    break;
                default:
                    vue.afficherMessage("Choix invalide. Saisissez 0, 1 ou 2.");
                    break;
            }
            choix = vue.demanderChoixSpecialites(medecin.getSpecialites());
        }
    }

    private void ajouterSpecialite(Medecin medecin) {
        List<String> proposees = new ArrayList<>(Specialite.listerLibelles());
        for (Specialite specialite : medecin.getSpecialites()) {
            proposees.remove(specialite.getLibelle());
        }
        if (proposees.isEmpty()) {
            vue.afficherMessage("Vous êtes déjà référencé dans toutes les spécialités proposées.");
            return;
        }

        int numero = choisir("Spécialités disponibles", proposees);
        if (numero < 0) {
            return;
        }
        Specialite specialite = Specialite.creer(proposees.get(numero));
        try {
            medecin.ajouterSpecialite(specialite);
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
            return;
        }
        if (sauvegarder(medecin)) {
            vue.afficherMessage("Spécialité ajoutée : " + specialite.getLibelle() + ".");
        } else {
            medecin.supprimerSpecialite(specialite);
        }
    }

    private void supprimerSpecialite(Medecin medecin) {
        List<Specialite> actuelles = new ArrayList<>(medecin.getSpecialites());
        if (actuelles.isEmpty()) {
            vue.afficherMessage("Vous n'avez aucune spécialité à retirer.");
            return;
        }

        List<String> libelles = new ArrayList<>();
        for (Specialite specialite : actuelles) {
            libelles.add(specialite.getLibelle());
        }
        int numero = choisir("Spécialité à retirer", libelles);
        if (numero < 0) {
            return;
        }
        Specialite specialite = actuelles.get(numero);
        medecin.supprimerSpecialite(specialite);
        if (sauvegarder(medecin)) {
            vue.afficherMessage("Spécialité retirée : " + specialite.getLibelle() + ".");
        } else {
            // On remet le médecin dans l'état enregistré dans le fichier.
            medecin.ajouterSpecialite(specialite);
        }
    }

    /** Renvoie l'indice de l'élément choisi, ou -1 si le médecin annule ou saisit un numéro invalide. */
    private int choisir(String titre, List<String> elements) {
        vue.afficherListeNumerotee(titre, elements);
        try {
            int numero = Integer.parseInt(vue.demanderTexte("Numéro").strip());
            if (numero == 0) {
                return -1;
            }
            if (numero >= 1 && numero <= elements.size()) {
                return numero - 1;
            }
        } catch (NumberFormatException erreur) {
            // Traité comme un numéro invalide ci-dessous.
        } catch (NoSuchElementException erreur) {
            return -1;
        }
        vue.afficherMessage("Numéro invalide. Saisissez un nombre de 0 à " + elements.size() + ".");
        return -1;
    }

    // US.M.03 : ajouter un horaire de disponibilité à l'une de ses spécialités.
    public void definirDisponibilites(Medecin medecin) {
        List<Specialite> specialites = medecin.getSpecialites();
        List<String> libelles = new ArrayList<>();
        for (Specialite specialite : specialites) {
            libelles.add(specialite.getLibelle() + " " + specialite.getDisponibilites());
        }
        if (libelles.isEmpty()) {
            vue.afficherMessage("Ajoutez d'abord une spécialité.");
            return;
        }
        int numero = choisir("Spécialité et disponibilités actuelles", libelles);
        if (numero < 0) {
            return;
        }
        try {
            LocalDate jour = RendezVousController.lireDate(vue.demanderTexte("Date (JJ/MM/AAAA)"));
            Creneau disponibilite = new Creneau(
                    jour.atTime(PatientController.lireHeure(vue.demanderTexte("Heure de début (ex. 09:00)"))),
                    jour.atTime(PatientController.lireHeure(vue.demanderTexte("Heure de fin (ex. 12:00)"))));
            medecin.ajouterDisponibilite(specialites.get(numero), disponibilite);
            if (sauvegarder(medecin)) {
                vue.afficherMessage("Disponibilité ajoutée : " + disponibilite + ".");
            }
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (NoSuchElementException erreur) {
            // Saisie interrompue : on revient au menu.
        }
    }

    // US.M.04 : définir les honoraires d'une de ses spécialités.
    public void definirHonoraires(Medecin medecin) {
        List<Specialite> specialites = medecin.getSpecialites();
        List<String> libelles = new ArrayList<>();
        for (Specialite specialite : specialites) {
            BigDecimal honoraires = specialite.getHonoraires();
            libelles.add(specialite.getLibelle() + " : " + (honoraires == null ? "non définis" : honoraires + " €"));
        }
        if (libelles.isEmpty()) {
            vue.afficherMessage("Ajoutez d'abord une spécialité.");
            return;
        }
        int numero = choisir("Spécialité et honoraires actuels", libelles);
        if (numero < 0) {
            return;
        }
        try {
            BigDecimal montant = PatientController.lireMontant(vue.demanderTexte("Honoraires de la consultation (€)"));
            specialites.get(numero).definirHonoraires(montant);
            if (sauvegarder(medecin)) {
                vue.afficherMessage("Honoraires enregistrés : " + montant + " €.");
            }
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (NoSuchElementException erreur) {
            // Saisie interrompue : on revient au menu.
        }
    }

    // US.M.09 : rédiger une ordonnance. RGPD : seulement pour un patient ayant eu rendez-vous avec ce médecin.
    public void redigerOrdonnance(Medecin medecin) {
        try {
            List<RendezVous> consultations = new ArrayList<>();
            List<String> libelles = new ArrayList<>();
            for (RendezVous rdv : rendezVous.lirePourMedecin(medecin.getId())) {
                if (rdv.getStatut() != StatutRdv.ANNULE) {
                    consultations.add(rdv);
                    libelles.add(rdv.getCreneau() + " - " + rdv.getMotif());
                }
            }
            if (consultations.isEmpty()) {
                vue.afficherMessage("Aucune consultation : vous ne pouvez rédiger que pour vos patients.");
                return;
            }
            int numero = choisir("Consultation concernée", libelles);
            if (numero < 0) {
                return;
            }
            List<String> medicaments = saisirMedicaments();
            List<String> analyses = saisirListe("Analyse à réaliser, ex. Glycémie"); // US.M.17
            Map<Medecin, String> specialistes = new LinkedHashMap<>();
            int choix = choisir("Spécialité du médecin à consulter (0 pour terminer)", Specialite.listerLibelles());
            while (choix >= 0) {
                String specialite = Specialite.listerLibelles().get(choix);
                List<Medecin> candidats = new ArrayList<>();
                List<String> noms = new ArrayList<>();
                for (Medecin autre : stockage.listerMedecins()) {
                    if (autre.exerce(specialite) && !autre.getId().equals(medecin.getId())) {
                        candidats.add(autre);
                        noms.add("Dr " + autre.getNom() + " " + autre.getPrenom());
                    }
                }
                if (candidats.isEmpty()) {
                    vue.afficherMessage("Aucun autre médecin en " + specialite + ".");
                } else {
                    int numeroMedecin = choisir("Médecin à consulter", noms);
                    if (numeroMedecin >= 0) {
                        specialistes.put(candidats.get(numeroMedecin), specialite);
                    }
                }
                choix = choisir("Spécialité du médecin à consulter (0 pour terminer)", Specialite.listerLibelles());
            }
            Ordonnance ordonnance = medecin.redigerOrdonnance(
                    consultations.get(numero).getIdPatient(), medicaments, analyses, specialistes);
            ordonnances.sauvegarder();
            vue.afficherMessage("Ordonnance n°" + ordonnance.getId() + " du " + ordonnance.getDate()
                    + " : médicaments " + ordonnance.getMedicaments()
                    + ", analyses " + ordonnance.getAnalyses()
                    + ", spécialistes " + ordonnance.getSpecialistes() + ".");
            vue.afficherMessage("Code de l'ordonnance à donner au patient : " + ordonnance.getCode());
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible de lire vos rendez-vous ou d'enregistrer l'ordonnance : " + erreur.getMessage());
        } catch (NoSuchElementException erreur) {
            // Saisie interrompue : on revient au menu.
        }
    }

    // US.M.15 : agenda (rendez-vous à venir) et planning (disponibilités à venir).
    public void consulterAgenda(Medecin medecin) {
        try {
            vue.afficherMessage("=== Mes rendez-vous à venir ===");
            List<RendezVous> agenda = medecin.consulterAgenda(rendezVous.lirePourMedecin(medecin.getId()));
            if (agenda.isEmpty()) {
                vue.afficherMessage("Aucun rendez-vous.");
            }
            for (RendezVous rdv : agenda) { // US.M.16 : motif de consultation renseigné par le patient
                vue.afficherMessage("- " + rdv.getCreneau() + " - " + rdv.getSpecialite() + " - " + rdv.getMotif()
                        + " - " + rdv.getStatut());
            }
            vue.afficherMessage("=== Mon planning (disponibilités) ===");
            for (Specialite specialite : medecin.getSpecialites()) {
                for (Creneau disponibilite : specialite.getDisponibilites()) {
                    if (disponibilite.estAVenir()) {
                        vue.afficherMessage("- " + disponibilite + " - " + specialite.getLibelle());
                    }
                }
            }
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible de lire vos rendez-vous : " + erreur.getMessage());
        }
    }

    // Blocage après une annulation tardive : c'est le médecin qui décide, avec une date de fin ;
    // le patient peut contester, et la contestation revient ici.
    private List<RendezVous> blocagesAExaminer(Medecin medecin) throws IOException {
        List<RendezVous> aExaminer = new ArrayList<>();
        for (RendezVous rdv : rendezVous.lirePourMedecin(medecin.getId())) {
            if (rdv.estADecider() || (rdv.estConteste() && rdv.estBloquant())) {
                aExaminer.add(rdv);
            }
        }
        return aExaminer;
    }

    // Prévient le médecin à sa connexion.
    public void signalerAnnulationsTardives(Medecin medecin) {
        try {
            int nombre = blocagesAExaminer(medecin).size();
            if (nombre > 0) {
                vue.afficherMessage("Vous avez " + nombre + " annulation(s) tardive(s) ou contestation(s) à examiner (choix 11).");
            }
        } catch (IOException erreur) {
            // Rien à signaler si les rendez-vous ne peuvent pas être lus ; le choix 11 affichera l'erreur.
        }
    }

    public void deciderBlocages(Medecin medecin) {
        try {
            List<RendezVous> aExaminer = blocagesAExaminer(medecin);
            if (aExaminer.isEmpty()) {
                vue.afficherMessage("Aucune annulation tardive à examiner.");
                return;
            }
            List<String> libelles = new ArrayList<>();
            for (RendezVous rdv : aExaminer) {
                libelles.add(rdv.getCreneau() + " - " + rdv.getMotif() + (rdv.estConteste()
                        ? " - blocage jusqu'au " + rdv.getBloqueJusquau().format(FORMAT_DATE) + " CONTESTÉ par le patient"
                        : " - annulé tardivement"));
            }
            int numero = choisir("Annulation à examiner", libelles);
            if (numero < 0) {
                return;
            }
            String saisie = vue.demanderTexte("Bloquer ce patient jusqu'au (JJ/MM/AAAA, vide pour ne pas bloquer)").strip();
            RendezVous rdv = aExaminer.get(numero);
            rdv.deciderBlocage(saisie.isEmpty() ? null : RendezVousController.lireDate(saisie));
            rendezVous.enregistrer(rdv);
            vue.afficherMessage(rdv.estBloquant()
                    ? "Patient bloqué jusqu'au " + rdv.getBloqueJusquau().format(FORMAT_DATE) + "."
                    : "Patient non bloqué.");
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible de lire ou d'enregistrer vos rendez-vous : " + erreur.getMessage());
        } catch (NoSuchElementException erreur) {
            // Saisie interrompue : retour au menu.
        }
    }

    // US.M.10 : copie des résultats des analyses que j'ai prescrites.
    public void consulterResultatsAnalyses(Medecin medecin) {
        List<Ordonnance> recues = medecin.consulterResultatsAnalyses();
        if (recues.isEmpty()) {
            vue.afficherMessage("Aucun résultat d'analyse reçu.");
        }
        for (Ordonnance ordonnance : recues) {
            vue.afficherMessage("Ordonnance n°" + ordonnance.getId() + " du " + ordonnance.getDate() + " : "
                    + String.join(", ", ordonnance.getResultatsAnalyses()));
        }
    }

    // Saisit des éléments un par un jusqu'à une ligne vide.
    // US.M.09 : chaque médicament est choisi dans la base publique des médicaments (dossier juridique, rubrique m),
    // pour que la pharmacie retrouve exactement le même nom.
    private List<String> saisirMedicaments() {
        List<String> medicaments = new ArrayList<>();
        BaseMedicaments base;
        try {
            base = BaseMedicaments.officielle();
        } catch (IOException erreur) {
            vue.afficherMessage("Base publique des médicaments introuvable (" + BaseMedicaments.FICHIER
                    + ") : ordonnance sans médicament.");
            return medicaments;
        }
        String recherche = vue.demanderTexte("Médicament à rechercher, ex. doliprane 1000 (vide pour terminer)").strip();
        while (!recherche.isEmpty()) {
            List<String> trouves = base.rechercher(recherche, 20);
            if (trouves.isEmpty()) {
                vue.afficherMessage("Aucun médicament de la base publique ne correspond à « " + recherche + " ».");
            } else {
                int numero = choisir("Médicaments trouvés (20 au plus, précisez la recherche si besoin)", trouves);
                if (numero >= 0 && !medicaments.contains(trouves.get(numero))) {
                    medicaments.add(trouves.get(numero));
                }
            }
            recherche = vue.demanderTexte("Médicament à rechercher, ex. doliprane 1000 (vide pour terminer)").strip();
        }
        return medicaments;
    }

    private List<String> saisirListe(String libelle) {
        List<String> elements = new ArrayList<>();
        String saisie = vue.demanderTexte(libelle + " (vide pour terminer)").strip();
        while (!saisie.isEmpty()) {
            elements.add(saisie);
            saisie = vue.demanderTexte(libelle + " (vide pour terminer)").strip();
        }
        return elements;
    }

    // US.M.06 : fournir un diplôme ou une certification à faire vérifier par la modération.
    public void fournirCertification(Medecin medecin) {
        List<String> fournies = medecin.getCertifications();
        vue.afficherMessage("Documents fournis : " + (fournies.isEmpty() ? "aucun" : String.join(", ", fournies)));
        try {
            String document = vue.demanderTexte("Diplôme ou certification, ex. Doctorat (vide pour annuler)").strip();
            if (document.isEmpty()) {
                return;
            }
            medecin.fournirCertifications(List.of(document));
            if (sauvegarder(medecin)) {
                vue.afficherMessage("Document transmis à la modération pour vérification.");
            }
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (NoSuchElementException erreur) {
            // Saisie interrompue : on revient au menu.
        }
    }

    // DSA / RGPD : consulter le statut de validation de son profil et contester un refus.
    public void consulterStatutValidation(Medecin medecin) {
        try {
            DecisionEnregistree decision = moderation.lirePourMedecin(medecin.getId());
            if (decision == null) {
                vue.afficherMessage("Statut de validation : En attente de vérification par la modération.");
                return;
            }
            if (decision.statut().equals("VALIDE")) {
                vue.afficherMessage("Statut de validation : Validé (" + decision.detail() + ").");
                vue.afficherMessage("Conformément au RGPD, vos diplômes ont été supprimés après validation.");
                return;
            }
            if (decision.statut().equals("CONTESTE")) {
                vue.afficherMessage("Statut de validation : Contesté (en attente d'un nouvel examen).");
                vue.afficherMessage("Motif du refus : " + decision.detail());
                vue.afficherMessage("Votre contestation : " + decision.contestation());
                return;
            }
            // Cas REFUSE : affiche la raison et propose de contester
            vue.afficherMessage("Statut de validation : Refusé.");
            vue.afficherMessage("Motif du refus : " + decision.detail());
            String choix = vue.demanderTexte("1. Contester cette décision / 0. Retour").strip();
            if (choix.equals("1")) {
                String justification = vue.demanderTexte("Expliquez pourquoi vous contestez ce refus");
                moderation.enregistrerContestation(medecin.getId(), justification);
                vue.afficherMessage("Votre contestation a été transmise à la modération.");
            }
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible de consulter le statut de validation : " + erreur.getMessage());
        } catch (NoSuchElementException erreur) {
            // Saisie interrompue : on revient au menu.
        }
    }

    private boolean sauvegarder(Medecin medecin) {
        try {
            stockage.enregistrerMedecin(medecin);
            return true;
        } catch (IOException | IllegalStateException erreur) {
            vue.afficherMessage("Impossible d'enregistrer vos modifications : " + erreur.getMessage());
            return false;
        }
    }
}
