package controller;

import java.nio.file.Path;
import java.util.concurrent.CancellationException;

import model.utilisateur.Medecin;
import model.utilisateur.Moderateur;
import model.utilisateur.Patient;
import model.utilisateur.Pharmaceutique;
import model.utilisateur.Utilisateur;
import persistence.StockStorage;
import view.AccueilView;
import view.PatientView;
import view.PharmacieView;

/** Navigation du menu ; les regles metier resteront dans le modele. */
public class AccueilController {
    private final AccueilView vue;
    private final UtilisateurController utilisateurs;
    private final MedecinController medecins;
    private final ModerateurController moderateurs;

    public AccueilController(AccueilView vue, UtilisateurController utilisateurs, MedecinController medecins,
                             ModerateurController moderateurs) {
        this.vue = vue;
        this.utilisateurs = utilisateurs;
        this.medecins = medecins;
        this.moderateurs = moderateurs;
    }

    public void demarrer() {
        boolean continuer = true;

        while (continuer) {
            String choix = vue.demanderChoix();

            try {
                switch (choix) {
                    case "1":
                        utilisateurs.inscrire();
                        break;
                    case "2":
                        Utilisateur utilisateurConnecte = utilisateurs.seConnecter();
                        if (utilisateurConnecte != null) {
                            continuer = ouvrirEspacePersonnel(utilisateurConnecte);
                        }
                        break;
                    case "3":
                        medecins.consulterMedecinsProches();
                        break;
                    case "5":
                        medecins.consulterSpecialites();
                        break;
                    case "6":
                        medecins.consulterFicheMedecin();
                        break;
                    case "7":
                        new LaboratoireController(vue).deposerResultat();
                        break;
                    case "0":
                        continuer = false;
                        break;
                    default:
                        vue.afficherMessage("Choix invalide.");
                        break;
                }
            } catch (CancellationException annulation) {
                // Retour au menu courant.
            }
        }
    }

    // true revient au menu public. false quitte l'application.
    private boolean ouvrirEspacePersonnel(Utilisateur utilisateur) {
        // Un patient a son propre espace (US patient santé et santé+)
        if (utilisateur instanceof Patient) {
            PatientController espacePatient = new PatientController(new PatientView(vue), utilisateurs, medecins);
            espacePatient.ouvrirEspace((Patient) utilisateur);
            return true;
        }
        // Une pharmacie a son propre espace (US.PH1 a US.PH4)
        if (utilisateur instanceof Pharmaceutique) {
            StockStorage stocks = new StockStorage(Path.of("data/pharmacies"));
            new PharmacieController(new PharmacieView(vue), (Pharmaceutique) utilisateur, stocks,
                    utilisateurs).demarrer();
            return true;
        }
        // Un modérateur a son propre espace (US.MR.1 et US.MR.2)
        if (utilisateur instanceof Moderateur moderateur) {
            moderateurs.ouvrirEspace(moderateur);
            return true;
        }
        if (utilisateur instanceof Medecin medecin) {
            medecins.signalerAnnulationsTardives(medecin);
        }
        while (true) {
            String choix = vue.demanderChoixEspacePersonnel(utilisateur);
            try {
                if (choix.equals("1")) {
                    if (utilisateurs.ouvrirConfigurationCompte(utilisateur)) {
                        return true;
                    }
                } else if (choix.equals("2")) {
                    vue.afficherMessage("Tu es déconnecté.");
                    return true;
                } else if (choix.equals("3") && utilisateur instanceof Medecin medecin) {
                    medecins.gererSpecialites(medecin);
                } else if (choix.equals("4") && utilisateur instanceof Medecin medecin) {
                    medecins.fournirCertification(medecin);
                } else if (choix.equals("5") && utilisateur instanceof Medecin medecin) {
                    medecins.definirDisponibilites(medecin);
                } else if (choix.equals("6") && utilisateur instanceof Medecin medecin) {
                    medecins.definirHonoraires(medecin);
                } else if (choix.equals("7") && utilisateur instanceof Medecin medecin) {
                    medecins.redigerOrdonnance(medecin);
                } else if (choix.equals("8") && utilisateur instanceof Medecin medecin) {
                    medecins.definirPositionCabinet(medecin);
                } else if (choix.equals("9") && utilisateur instanceof Medecin medecin) {
                    medecins.consulterResultatsAnalyses(medecin);
                } else if (choix.equals("10") && utilisateur instanceof Medecin medecin) {
                    medecins.consulterAgenda(medecin);
                } else if (choix.equals("11") && utilisateur instanceof Medecin medecin) {
                    medecins.deciderBlocages(medecin);
                } else if (choix.equals("12") && utilisateur instanceof Medecin medecin) {
                    medecins.consulterStatutValidation(medecin);
                } else if (choix.equals("0")) {
                    return false;
                } else {
                    vue.afficherMessage("Choix invalide.");
                }
            } catch (CancellationException annulation) {
                // Retour au menu courant.
            }
        }
    }
}
