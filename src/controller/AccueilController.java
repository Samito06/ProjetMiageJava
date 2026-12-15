package controller;

import view.AccueilView;

/** Navigation du menu ; les regles metier resteront dans le modele. */
public class AccueilController {
    private final AccueilView vue;

    public AccueilController(AccueilView vue) {
        this.vue = vue;
    }

    public void demarrer() {
        boolean continuer = true;

        while (continuer) {
            String choix = vue.demanderChoix();

            switch (choix) {
                case "1":
                    // TODO US.U.NI.1 : ouvrir le parcours de creation de compte.
                    vue.afficherMessage("Creation de compte : fonctionnalite a implementer.");
                    break;
                case "2":
                    // TODO US.U.NI.2 : ouvrir le parcours de connexion.
                    vue.afficherMessage("Connexion : fonctionnalite a implementer.");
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
}
