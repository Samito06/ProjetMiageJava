package model.medical;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import model.utilisateur.Medecin;

/**
 * Ordonnance numerique (voir UML).
 * Partie pharmacie : medicaments prescrits et medicaments deja delivres (US.PH2, US.PH3).
 * A completer par l'equipe medecin : date, specialite du prescripteur, specialistes,
 * analyses, resultats, parcours (US.M.09, US.M.17, US.MG.01).
 */
public class Ordonnance {
    // Toutes les ordonnances, retrouvables par leur id (sauvegardées par OrdonnanceStorage).
    private static final Map<Long, Ordonnance> ORDONNANCES = new HashMap<>();
    private static long dernierId = 0;
    // Code secret donné au patient (comme le QR code de l'ordonnance numérique) :
    // la pharmacie et le laboratoire ne peuvent ouvrir une ordonnance qu'avec ce code.
    private static final String CARACTERES = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"; // sans 0/O, 1/I/L
    private static final SecureRandom HASARD = new SecureRandom();

    private final long id;
    // RGPD : seulement l'identifiant du patient, aucune autre donnée personnelle.
    private final UUID idPatient;
    private final UUID idMedecin; // prescripteur, qui reçoit les résultats (US.M.10)
    private final LocalDate date;
    private final String code;
    private final List<String> medicaments = new ArrayList<>();
    private final List<String> medicamentsDelivres = new ArrayList<>();
    private final List<String> specialistes = new ArrayList<>();
    private final List<String> analyses = new ArrayList<>();
    private final List<String> resultatsAnalyses = new ArrayList<>();

    public Ordonnance(UUID idPatient, UUID idMedecin) {
        this(dernierId + 1, idPatient, idMedecin, LocalDate.now(), null);
    }

    private Ordonnance(long id, UUID idPatient, UUID idMedecin, LocalDate date, String code) {
        if (idPatient == null) {
            throw new IllegalArgumentException("Une ordonnance doit être associée à un patient.");
        }
        this.id = id;
        this.idPatient = idPatient;
        this.idMedecin = idMedecin;
        this.date = date;
        this.code = (code == null || trouverParCode(code) != null) ? genererCode() : normaliser(code);
        dernierId = Math.max(dernierId, id);
        ORDONNANCES.put(id, this);
    }

    // Recrée une ordonnance lue dans le fichier de sauvegarde.
    // code absent (ordonnance sauvegardée avant l'ajout des codes) : un nouveau code est créé.
    public static Ordonnance restaurer(long id, String code, UUID idPatient, UUID idMedecin, LocalDate date,
                                       List<String> medicaments, List<String> delivres, List<String> analyses,
                                       List<String> specialistes, List<String> resultats) {
        Ordonnance ordonnance = new Ordonnance(id, idPatient, idMedecin, date, code);
        medicaments.forEach(ordonnance::ajouterMedicament);
        delivres.forEach(ordonnance::marquerDelivre);
        analyses.forEach(ordonnance::ajouterAnalyse);
        ordonnance.specialistes.addAll(specialistes);
        ordonnance.resultatsAnalyses.addAll(resultats);
        return ordonnance;
    }

    public static List<Ordonnance> toutes() {
        return List.copyOf(ORDONNANCES.values());
    }

    // US.M.09 : médecin précis à consulter, ex. "Dr Martin Paul (Dermatologue)".
    public void ajouterSpecialiste(Medecin medecin, String specialite) {
        if (!medecin.exerce(specialite)) {
            throw new IllegalArgumentException("Ce médecin n'exerce pas en " + specialite + ".");
        }
        String specialiste = "Dr " + medecin.getNom() + " " + medecin.getPrenom() + " (" + specialite + ")";
        if (!specialistes.contains(specialiste)) {
            specialistes.add(specialiste);
        }
    }

    public List<String> getSpecialistes() {
        return Collections.unmodifiableList(specialistes);
    }

    // US.M.17 : analyse médicale prescrite, ex. "Glycémie".
    public void ajouterAnalyse(String type) {
        if (!type.isBlank() && !analyses.contains(type.strip())) {
            analyses.add(type.strip());
        }
    }

    public List<String> getAnalyses() {
        return Collections.unmodifiableList(analyses);
    }

    // US.M.10 : résultat déposé par le laboratoire, seulement pour une analyse prescrite.
    public void ajouterResultat(String analyse, String resultat) {
        if (!analyses.contains(analyse) || resultat.isBlank()) {
            throw new IllegalArgumentException("Résultat vide ou analyse non prescrite.");
        }
        resultatsAnalyses.add(analyse + " : " + resultat.strip());
    }

    public List<String> getResultatsAnalyses() {
        return Collections.unmodifiableList(resultatsAnalyses);
    }

    public UUID getIdMedecin() {
        return idMedecin;
    }

    public UUID getIdPatient() {
        return idPatient;
    }

    public LocalDate getDate() {
        return date;
    }

    public static Ordonnance trouver(long id) {
        return ORDONNANCES.get(id);
    }

    // Pharmacie et laboratoire : on retrouve l'ordonnance seulement avec son code secret.
    public static Ordonnance trouverParCode(String code) {
        if (code == null) {
            return null;
        }
        String cherche = normaliser(code);
        for (Ordonnance ordonnance : ORDONNANCES.values()) {
            if (ordonnance.code.equals(cherche)) {
                return ordonnance;
            }
        }
        return null;
    }

    // "a7k2 9qxm" ou "A7K2-9QXM" -> "A7K2-9QXM"
    private static String normaliser(String code) {
        String brut = code.toUpperCase().replaceAll("[^A-Z0-9]", "");
        return brut.length() == 8 ? brut.substring(0, 4) + "-" + brut.substring(4) : brut;
    }

    // 8 caractères tirés au hasard (31^8 possibilités, impossible à deviner), ex. "A7K2-9QXM".
    private static String genererCode() {
        String code;
        do {
            StringBuilder brut = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                brut.append(CARACTERES.charAt(HASARD.nextInt(CARACTERES.length())));
            }
            code = normaliser(brut.toString());
        } while (trouverParCode(code) != null);
        return code;
    }

    public String getCode() {
        return code;
    }

    public boolean ajouterMedicament(String nom) {
        nom = nom.strip();
        if (nom.isEmpty() || medicaments.contains(nom)) {
            return false;
        }
        medicaments.add(nom);
        return true;
    }

    // US.PH2 : la pharmacie ne lit que la liste des medicaments, en lecture seule.
    public List<String> getMedicaments() {
        return Collections.unmodifiableList(medicaments);
    }

    public List<String> getMedicamentsDelivres() {
        return Collections.unmodifiableList(medicamentsDelivres);
    }

    public boolean contient(String nom) {
        return medicaments.contains(nom);
    }

    public boolean estDelivre(String nom) {
        return medicamentsDelivres.contains(nom);
    }

    // US.PH3 : appele par la pharmacie quand elle donne un medicament.
    public void marquerDelivre(String nom) {
        if (contient(nom) && !estDelivre(nom)) {
            medicamentsDelivres.add(nom);
        }
    }

    // US.PH3 : delivree en tout ou en partie
    public boolean estDelivree() {
        return !medicaments.isEmpty() && medicamentsDelivres.containsAll(medicaments);
    }

    public boolean estPartiellementDelivree() {
        return !medicamentsDelivres.isEmpty() && !estDelivree();
    }

    public long getId() {
        return id;
    }
}
