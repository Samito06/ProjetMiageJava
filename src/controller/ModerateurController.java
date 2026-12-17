package controller;

import java.io.IOException;
import java.util.List;
import java.util.NoSuchElementException;

import model.utilisateur.Medecin;
import model.utilisateur.Moderateur;
import persistence.JsonStorage;
import persistence.ModerationStorage;
import view.ModerateurView;

/** Espace modérateur : gère US.MR.1, US.MR.2, US.MR.4 et US.MR.5. */
public class ModerateurController {
    private final ModerateurView vue;
    private final JsonStorage stockage;
    private final ModerationStorage stockageModeration;
    private final UtilisateurController utilisateurs;

    public ModerateurController(ModerateurView vue, JsonStorage stockage, ModerationStorage stockageModeration,
                                UtilisateurController utilisateurs) {
        this.vue = vue;
        this.stockage = stockage;
        this.stockageModeration = stockageModeration;
        this.utilisateurs = utilisateurs;
    }

    public void ouvrirEspace(Moderateur moderateur) {
        try {
            stockageModeration.charger(moderateur);
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible de charger les décisions enregistrées : " + erreur.getMessage());
        }

        boolean continuer = true;
        while (continuer) {
            try {
                String choix = vue.demanderChoix(moderateur);
                switch (choix) {
                    case "1":
                        verifierDocuments(moderateur);
                        break;
                    case "2":
                        validerOuRefuserMedecin(moderateur);
                        break;
                    case "3":
                        consulterDossiersEnAttente(moderateur);
                        break;
                    case "4":
                        continuer = !utilisateurs.ouvrirConfigurationCompte(moderateur);
                        break;
                    case "0":
                        vue.afficherMessage("Tu es déconnecté.");
                        continuer = false;
                        break;
                    default:
                        vue.afficherMessage("Choix invalide. Saisis un nombre de 0 à 4.");
                        break;
                }
            } catch (IllegalArgumentException erreur) {
                vue.afficherMessage("Erreur : " + erreur.getMessage());
            } catch (NoSuchElementException erreur) {
                continuer = false;
            }
        }
    }

    // US.MR.1 : consulter et vérifier les diplômes et certifications d'un médecin
    private void verifierDocuments(Moderateur moderateur) {
        Medecin medecin = selectionnerMedecin(moderateur);
        if (medecin == null) {
            return;
        }
        List<String> documents = moderateur.consulterCertifications(medecin);
        vue.afficherDocumentsMedecin(medecin, documents, moderateur);
    }

    // US.MR.2 et US.MR.5 : accepter ou refuser le profil d'un médecin avec motif de refus
    private void validerOuRefuserMedecin(Moderateur moderateur) {
        Medecin medecin = selectionnerMedecin(moderateur);
        if (medecin == null) {
            return;
        }
        traiterDossierMedecin(moderateur, medecin);
    }

    // US.MR.4 : consulter la liste des dossiers en attente et permettre d'en traiter un directement
    private void consulterDossiersEnAttente(Moderateur moderateur) {
        List<Medecin> medecins;
        try {
            medecins = stockage.listerMedecins();
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible de charger les médecins : " + erreur.getMessage());
            return;
        }

        List<Medecin> enAttente = moderateur.consulterDossiersEnAttente(medecins);
        if (enAttente.isEmpty()) {
            vue.afficherMessage("Aucun dossier en attente de vérification.");
            return;
        }

        vue.afficherDossiersEnAttente(enAttente, moderateur);
        try {
            int numero = Integer.parseInt(vue.demanderTexte("Numéro du dossier à traiter (0 pour retour)").strip());
            if (numero == 0) {
                return;
            }
            if (numero >= 1 && numero <= enAttente.size()) {
                traiterDossierMedecin(moderateur, enAttente.get(numero - 1));
                return;
            }
        } catch (NumberFormatException erreur) {
            // traité juste en dessous
        }
        vue.afficherMessage("Numéro invalide.");
    }

    private void traiterDossierMedecin(Moderateur moderateur, Medecin medecin) {
        List<String> documents = moderateur.consulterCertifications(medecin);
        vue.afficherDocumentsMedecin(medecin, documents, moderateur);

        if (moderateur.estMedecinVerifie(medecin)) {
            vue.afficherMessage("Ce médecin est déjà validé.");
            return;
        }

        String decision = vue.demanderDecision();
        if (decision.equals("1")) {
            moderateur.validerMedecin(medecin, true, null);
            sauvegarderDecisions(moderateur);
            try {
                stockage.enregistrerMedecin(medecin);
            } catch (IOException erreur) {
                vue.afficherMessage("Impossible de supprimer les diplômes du fichier comptes : " + erreur.getMessage());
            }
            vue.afficherMessage("Profil médecin validé (" + moderateur.getMentionVerification(medecin)
                    + "). Les diplômes ont été supprimés (RGPD).");
        } else if (decision.equals("2")) {
            String motif = vue.demanderMotifRefus();
            moderateur.validerMedecin(medecin, false, motif);
            sauvegarderDecisions(moderateur);
            vue.afficherMessage("Profil médecin refusé. Motif enregistré : " + moderateur.getMotifRefus(medecin));
        } else if (decision.equals("0")) {
            vue.afficherMessage("Action annulée.");
        } else {
            vue.afficherMessage("Choix invalide.");
        }
    }

    private void sauvegarderDecisions(Moderateur moderateur) {
        try {
            stockageModeration.sauvegarder(moderateur);
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible d'enregistrer la décision : " + erreur.getMessage());
        }
    }

    private Medecin selectionnerMedecin(Moderateur moderateur) {
        List<Medecin> medecins;
        try {
            medecins = stockage.listerMedecins();
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible de charger les médecins : " + erreur.getMessage());
            return null;
        }

        if (medecins.isEmpty()) {
            vue.afficherMessage("Aucun médecin inscrit pour le moment.");
            return null;
        }

        vue.afficherListeMedecins(medecins, moderateur);
        try {
            int numero = Integer.parseInt(vue.demanderTexte("Numéro du médecin").strip());
            if (numero == 0) {
                return null;
            }
            if (numero >= 1 && numero <= medecins.size()) {
                return medecins.get(numero - 1);
            }
        } catch (NumberFormatException erreur) {
            // traité juste en dessous
        }
        vue.afficherMessage("Numéro invalide.");
        return null;
    }
}
