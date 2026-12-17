package controller;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CancellationException;

import model.medical.Ordonnance;
import model.utilisateur.Pharmaceutique;
import persistence.BaseMedicaments;
import persistence.OrdonnanceStorage;
import persistence.StockStorage;
import view.PharmacieView;

/** Relie le menu de la pharmacie aux methodes de Pharmaceutique (US.PH1 a US.PH4). */
public class PharmacieController {
    private final PharmacieView vue;
    private final Pharmaceutique pharmacie;
    private final StockStorage stockage;
    private final UtilisateurController utilisateurs;

    public PharmacieController(PharmacieView vue, Pharmaceutique pharmacie, StockStorage stockage,
                               UtilisateurController utilisateurs) {
        this.vue = vue;
        this.pharmacie = pharmacie;
        this.stockage = stockage;
        this.utilisateurs = utilisateurs;
        try {
            stockage.charger(pharmacie);          // on retrouve le stock du dernier lancement
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible de charger le stock : " + erreur.getMessage());
        }
    }

    public void demarrer() {
        while (true) {
            String choix = vue.demanderChoix(pharmacie.getNomPharmacie());
            try {
                switch (choix) {
                    case "1" -> configurerMedicament();
                    case "2" -> vue.afficherStock(pharmacie.getStock(), pharmacie.getMedicamentsEnRupture());
                    case "3" -> consulterOrdonnance();
                    case "4" -> delivrer();
                    case "5" -> {
                        if (utilisateurs.ouvrirConfigurationCompte(pharmacie)) {
                            return;
                        }
                    }
                    case "0" -> { return; }
                    default -> vue.afficherMessage("Choix invalide.");
                }
            } catch (CancellationException annulation) {
                // Retour au menu courant.
            }
        }
    }

    // US.PH1 : le médicament est choisi dans la base publique des médicaments (dossier juridique, rubrique m).
    private void configurerMedicament() {
        try {
            String nom = choisirDansLaBase();
            if (nom == null) {
                return;
            }
            int quantite = Integer.parseInt(vue.demanderTexte("Quantité en stock"));
            List<String> specialites = vue.demanderListe("Spécialités concernées (séparées par des virgules)");
            pharmacie.configurerMedicament(nom, quantite, specialites);
            sauvegarder();
            vue.afficherMessage("Médicament enregistré.");
        } catch (NumberFormatException erreur) {
            vue.afficherMessage("La quantité doit être un nombre entier.");
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        }
    }

    // Recherche par mots ("doliprane 1000"), puis choix dans la liste ; null si annulé ou introuvable.
    private String choisirDansLaBase() {
        BaseMedicaments base;
        try {
            base = BaseMedicaments.officielle();
        } catch (IOException erreur) {
            vue.afficherMessage("Base publique des médicaments introuvable (" + BaseMedicaments.FICHIER + ").");
            return null;
        }
        String recherche = vue.demanderTexte("Médicament à rechercher (ex. doliprane 1000)");
        if (recherche.isBlank()) {
            return null;
        }
        List<String> trouves = base.rechercher(recherche, 20);
        if (trouves.isEmpty()) {
            vue.afficherMessage("Aucun médicament de la base publique ne correspond à « " + recherche + " ».");
            return null;
        }
        int numero = vue.choisir("Médicaments trouvés (20 au plus, précisez la recherche si besoin)", trouves);
        return numero < 0 ? null : trouves.get(numero);
    }

    // US.PH2
    private void consulterOrdonnance() {
        Ordonnance ordonnance = demanderOrdonnance();
        if (ordonnance != null) {
            vue.afficherOrdonnance(ordonnance);
        }
    }

    // US.PH3 + US.PH4
    private void delivrer() {
        Ordonnance ordonnance = demanderOrdonnance();
        if (ordonnance == null) {
            return;
        }
        vue.afficherOrdonnance(ordonnance);
        if (ordonnance.estDelivree()) {
            vue.afficherMessage("Cette ordonnance a déjà été entièrement délivrée.");
            return;
        }
        List<String> disponibles = ordonnance.getMedicaments().stream().filter(nom -> !ordonnance.estDelivre(nom)).toList();
        List<String> medicaments = vue.choisirMedicaments(disponibles);
        if (medicaments.isEmpty()) {
            vue.afficherMessage("Aucun médicament choisi.");
            return;
        }
        try {
            pharmacie.delivrer(ordonnance, medicaments);
            sauvegarder();
            vue.afficherMessage("Délivrance enregistrée.");
            vue.afficherOrdonnance(ordonnance);
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage("Délivrance refusée : " + erreur.getMessage());
        }
    }

    private void sauvegarder() {
        try {
            stockage.sauvegarder(pharmacie);
            new OrdonnanceStorage(Path.of("data/json/ordonnances.json")).sauvegarder(); // médicaments délivrés
        } catch (IOException erreur) {
            vue.afficherMessage("Attention : le stock ou l'ordonnance n'a pas pu être sauvegardé (" + erreur.getMessage() + ").");
        }
    }

    private Ordonnance demanderOrdonnance() {
        try {
            return pharmacie.consulterOrdonnance(vue.demanderTexte("Code de l'ordonnance (donné par le patient)"));
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        }
        return null;
    }
}
