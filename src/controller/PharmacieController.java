package controller;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import model.medical.Ordonnance;
import model.utilisateur.Pharmaceutique;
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

    // Renvoie true pour revenir au menu public après une suppression.
    public boolean demarrer() {
        boolean continuer = true;
        while (continuer) {
            String choix;
            try {
                choix = vue.demanderChoix(pharmacie.getNomPharmacie());
            } catch (NoSuchElementException erreur) {
                choix = "0";
            }
            switch (choix) {
                case "1" -> configurerMedicament();
                case "2" -> vue.afficherStock(pharmacie.getStock(), pharmacie.getMedicamentsEnRupture());
                case "3" -> consulterOrdonnance();
                case "4" -> delivrer();
                case "5" -> {
                    if (utilisateurs.ouvrirConfigurationCompte(pharmacie)) {
                        return true;
                    }
                }
                case "0" -> {
                    continuer = false;
                }
                default -> vue.afficherMessage("Choix invalide. Saisis un nombre de 0 à 5.");
            }
        }
        return false;
    }

    // US.PH1
    private void configurerMedicament() {
        try {
            String nom = vue.demanderTexte("Nom du médicament");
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
        List<String> medicaments = vue.demanderListe("Médicaments à délivrer (séparés par des virgules, ou « tout »)");
        if (medicaments.size() == 1 && medicaments.get(0).equalsIgnoreCase("tout")) {
            medicaments = new ArrayList<>();
            for (String nom : ordonnance.getMedicaments()) {
                if (!ordonnance.estDelivre(nom)) {
                    medicaments.add(nom);
                }
            }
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
            long numero = Long.parseLong(vue.demanderTexte("Numéro de l'ordonnance"));
            return pharmacie.consulterOrdonnance(numero);
        } catch (NumberFormatException erreur) {
            vue.afficherMessage("Le numéro doit être un nombre.");
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        }
        return null;
    }
}
