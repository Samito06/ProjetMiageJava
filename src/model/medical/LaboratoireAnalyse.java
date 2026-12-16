package model.medical;

/** Laboratoire d'analyses : dépose les résultats sur l'ordonnance, le médecin prescripteur les reçoit (US.M.10). */
public class LaboratoireAnalyse {
    private final String nom;

    public LaboratoireAnalyse(String nom) {
        if (nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du laboratoire est obligatoire.");
        }
        this.nom = nom.strip();
    }

    public void deposerResultat(Ordonnance ordonnance, String analyse, String resultat) {
        ordonnance.ajouterResultat(analyse, resultat + " (" + nom + ")");
    }

    public String getNom() {
        return nom;
    }
}
