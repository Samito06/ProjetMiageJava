package controller;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.NoSuchElementException;

import model.medical.LaboratoireAnalyse;
import model.medical.Ordonnance;
import persistence.OrdonnanceStorage;
import view.AccueilView;

/**
 * Espace du laboratoire d'analyses (US.M.10) : dépôt d'un résultat sur une ordonnance.
 * RGPD : le laboratoire ne voit que les analyses prescrites, ni le patient ni les médicaments.
 */
public class LaboratoireController {
    private final AccueilView vue;
    private final OrdonnanceStorage ordonnances = new OrdonnanceStorage(Path.of("data/json/ordonnances.json"));

    public LaboratoireController(AccueilView vue) {
        this.vue = vue;
    }

    public void deposerResultat() {
        try {
            String[] labo = vue.champs("Déposer un résultat", "Nom du laboratoire", "Code de l’ordonnance fourni par le patient");
            LaboratoireAnalyse laboratoire = new LaboratoireAnalyse(labo[0]);
            // Le laboratoire n'ouvre l'ordonnance qu'avec le code donné par le patient.
            Ordonnance ordonnance = Ordonnance.trouverParCode(labo[1]);
            if (ordonnance == null || ordonnance.getAnalyses().isEmpty()) {
                vue.afficherMessage("Aucune analyse prescrite sur cette ordonnance.");
                return;
            }
            List<String> analyses = ordonnance.getAnalyses();
            int numero = vue.selection("Analyse concernée", analyses);
            if (numero < 1 || numero > analyses.size()) {
                return; // 0 : annuler
            }
            laboratoire.deposerResultat(ordonnance, analyses.get(numero - 1), vue.demanderTexte("Résultat"));
            ordonnances.sauvegarder();
            vue.afficherMessage("Résultat transmis au médecin prescripteur.");
        } catch (NumberFormatException erreur) {
            vue.afficherMessage("Numéro invalide.");
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (IOException erreur) {
            vue.afficherMessage("Le résultat n'a pas pu être enregistré : " + erreur.getMessage());
        } catch (NoSuchElementException erreur) {
            // Saisie interrompue : retour au menu.
        }
    }
}
