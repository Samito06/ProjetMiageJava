package controller;

import java.nio.file.Path;

import model.utilisateur.Medecin;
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

    public AccueilController(AccueilView vue, UtilisateurController utilisateurs, MedecinController medecins) {
        this.vue = vue;
        this.utilisateurs = utilisateurs;
        this.medecins = medecins;
    }

    public void demarrer() {
        boolean continuer = true;

        while (continuer) {
            String choix = vue.demanderChoix();

            switch (choix) {
                case "1":
                    utilisateurs.inscrire();
                    break;
                case "2":
                    Utilisateur utilisateurConnecte = utilisateurs.seConnecter();
                    if (utilisateurConnecte != null) {
                        ouvrirEspacePersonnel(utilisateurConnecte);
                        continuer = false;
                    }
                    break;
                case "3":
                    // TODO US.U.NI.4 : lancer la recherche de medecins.
                    vue.afficherMessage("Recherche de medecins : fonctionnalite a implementer.");
                    break;
                case "4":
                    // TODO US.P.S.4 : ouvrir le parcours de reservation.
                    vue.afficherMessage("Prise de rendez-vous : fonctionnalite a implementer.");
                    break;
                case "0":
                    vue.afficherMessage("Au revoir !");
                    continuer = false;
                    break;
                default:
                    vue.afficherMessage("Choix invalide. Saisissez un nombre de 0 a 4.");
                    break;
            }
        }
    }

    private void ouvrirEspacePersonnel(Utilisateur utilisateur) {
        // Un patient a son propre espace (US patient santé et santé+)
        if (utilisateur instanceof Patient) {
            PatientController espacePatient = new PatientController(new PatientView(vue));
            espacePatient.ouvrirEspace((Patient) utilisateur);
            return;
        }
        // Une pharmacie a son propre espace (US.PH1 a US.PH4)
        if (utilisateur instanceof Pharmaceutique) {
            StockStorage stocks = new StockStorage(Path.of("data/pharmacies"));
            new PharmacieController(new PharmacieView(vue), (Pharmaceutique) utilisateur, stocks).demarrer();
            return;
        }
        String choix = vue.demanderChoixEspacePersonnel(utilisateur);
        while (!choix.equals("0")) {
            if (utilisateur instanceof Medecin medecin && choix.equals("1")) {
                medecins.gererSpecialites(medecin);
            } else if (utilisateur instanceof Medecin medecin && choix.equals("2")) {
                medecins.fournirCertification(medecin);
            } else {
                vue.afficherMessage("Choix invalide.");
            }
            choix = vue.demanderChoixEspacePersonnel(utilisateur);
        }
        vue.afficherMessage("Au revoir !");
    }
}
