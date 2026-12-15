package model.medical;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Ordonnance numerique (voir UML).
 * Partie pharmacie : medicaments prescrits et medicaments deja delivres (US.PH2, US.PH3).
 * A completer par l'equipe medecin : date, specialite du prescripteur, specialistes,
 * analyses, resultats, parcours (US.M.09, US.M.17, US.MG.01).
 */
public class Ordonnance {
    // Toutes les ordonnances creees, retrouvables par leur id (en attendant la sauvegarde JSON).
    private static final Map<Long, Ordonnance> ORDONNANCES = new HashMap<>();
    private static long dernierId = 0;

    private final long id;
    private final List<String> medicaments = new ArrayList<>();
    private final List<String> medicamentsDelivres = new ArrayList<>();

    public Ordonnance() {
        dernierId++;
        this.id = dernierId;
        ORDONNANCES.put(id, this);
    }

    public static Ordonnance trouver(long id) {
        return ORDONNANCES.get(id);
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
