package view;

import java.util.List;
import java.util.Locale;

import model.rendezvous.Creneau;
import model.specialite.Specialite;
import model.utilisateur.Consentement;
import model.utilisateur.Medecin;
import model.utilisateur.Pharmaceutique;
import model.utilisateur.Utilisateur;
import model.utilisateur.Moderateur;

/** Vue graphique : affiche les messages et recueille les saisies. */
public class AccueilView {
    final Fenetre page;

    public AccueilView(Fenetre page) {
        this.page = page;
    }

    public String demanderChoix() {
        page.menu("Trouver un professionnel de santé", "Connectez-vous pour prendre rendez-vous et retrouver vos documents.");
        page.principale("2", "Se connecter");
        page.action("1", "Créer un compte");
        page.action("3", "Médecins à proximité");
        page.action("5", "Explorer les spécialités");
        page.action("6", "Consulter une fiche médecin");
        page.action("7", "Laboratoire • Déposer un résultat");
        page.action("0", "Quitter");
        return page.choisir();
    }

    public String demanderChoixEspacePersonnel(Utilisateur utilisateur) {
        page.menu("Espace médecin", "Bienvenue, Dr " + utilisateur.getPrenom() + " " + utilisateur.getNom());
        page.principale("10", "Mon agenda");
        page.action("5", "Mes disponibilités");
        page.action("3", "Mes spécialités");
        page.action("6", "Mes honoraires");
        page.action("7", "Rédiger une ordonnance");
        page.action("9", "Résultats d’analyses");
        page.action("8", "Adresse et position du cabinet");
        page.action("11", "Annulations tardives et blocages");
        page.action("4", "Diplômes et certifications");
        page.action("12", "Validation et contestation");
        page.action("1", "Mon compte");
        page.action("2", "Se déconnecter");
        return page.choisir();
    }

    public void afficherCatalogueSpecialites(List<String> specialites) {
        page.titre("Spécialités proposées");
        for (String specialite : specialites) {
            page.ligne("- " + specialite);
        }
    }

    public void afficherMedecinProche(Medecin medecin, double distance, Creneau creneau) {
        page.ligne(String.format(Locale.FRANCE, "Dr %s %s à %.1f km%s. Prochain créneau libre : %s", medecin.getPrenom(),
                medecin.getNom(), distance, medecin.getAdresseCabinet() == null ? "" : " (" + medecin.getAdresseCabinet() + ")",
                creneau));
    }

    public void afficherEnteteFicheMedecin(Medecin medecin) {
        page.titre("Fiche médecin");
        page.ligne("Dr " + medecin.getPrenom() + " " + medecin.getNom());
        if (medecin.getAdresseCabinet() != null) {
            page.ligne("Cabinet : " + medecin.getAdresseCabinet());
        }
        if (medecin.getSpecialites().isEmpty()) {
            page.ligne("Aucune spécialité renseignée.");
        }
    }

    public void afficherSpecialiteFiche(Specialite specialite, Creneau prochain) {
        page.ligne("- " + specialite.getLibelle());
        String honoraires = "non renseignés";
        if (specialite.getHonoraires() != null) {
            honoraires = specialite.getHonoraires().toPlainString() + " €";
        }
        page.ligne("  Honoraires : " + honoraires);
        if (prochain == null) {
            page.ligne("  Aucun créneau libre à venir.");
        } else {
            page.ligne("  Prochain créneau libre : " + prochain);
        }
    }

    public String demanderChoixConfigurationCompte(Utilisateur utilisateur) {
        page.menu("Configuration du compte");
        page.ligne("Nom : " + utilisateur.getNom());
        page.ligne("Prénom : " + utilisateur.getPrenom());
        page.ligne("Date de naissance : " + utilisateur.getDateNaissance());
        page.ligne("Adresse e-mail : " + utilisateur.getEmail());
        if (utilisateur instanceof Medecin) {
            page.ligne("Profil : médecin");
        } else if (utilisateur instanceof Pharmaceutique) {
            page.ligne("Profil : pharmaceutique");
        } else if (utilisateur instanceof Moderateur) {
            page.ligne("Profil : modérateur");
        } else {
            page.ligne("Profil : patient");
        }
        page.action("1", "Modifier mes informations personnelles");
        page.action("2", "Supprimer mon compte");
        page.action("3", "Données personnelles et consentements");
        page.action("0", "Retour");
        return page.choisir();
    }

    public String demanderChoixDonneesPersonnelles() {
        page.menu("Données personnelles et consentements");
        page.action("1", "Consulter mes données");
        page.action("2", "Exporter mes données");
        page.action("3", "Modifier mes consentements");
        page.action("0", "Retour");
        return page.choisir();
    }

    public String demanderChoixConsentement(Utilisateur utilisateur, List<Consentement> proposes) {
        page.menu("Mes consentements");
        for (int i = 0; i < proposes.size(); i++) {
            Consentement consentement = proposes.get(i);
            String etat = utilisateur.aConsenti(consentement) ? "oui" : "non";
            page.action(String.valueOf(i + 1), consentement.getDescription() + " [" + etat + "]");
        }
        page.ligne("Sélectionnez un consentement pour modifier votre choix.");
        page.action("0", "Retour");
        return page.choisir();
    }

    public boolean confirmerSuppressionCompte() {
        page.ligne("La suppression du compte est définitive et ferme ta session.");
        page.ligne("Les données associées feront l’objet d’une demande d’effacement à traiter.");
        return demanderTexte("Saisissez SUPPRIMER pour confirmer")
                .strip().equals("SUPPRIMER");
    }

    // US.M.01
    public String demanderChoixSpecialites(List<Specialite> specialites) {
        page.menu("Mes spécialités");
        if (specialites.isEmpty()) {
            page.ligne("Vous n'êtes référencé dans aucune spécialité.");
        } else {
            for (Specialite specialite : specialites) {
                page.ligne("- " + specialite.getLibelle());
            }
        }
        page.action("1", "Ajouter une spécialité");
        page.action("2", "Retirer une spécialité");
        page.action("0", "Retour");
        return page.choisir();
    }

    public int selection(String titre, List<String> elements) {
        return page.selection(titre, elements);
    }

    public int choisirOrientation(List<String> specialites) {
        page.titre("Orienter vers un spécialiste");
        for (int i = 0; i < specialites.size(); i++) page.action(String.valueOf(i + 1), specialites.get(i));
        page.principale("0", "Terminer et enregistrer l’ordonnance");
        return Integer.parseInt(page.choisir()) - 1;
    }

    public String demanderTexte(String libelle) {
        return champs("Saisie", libelle)[0];
    }

    public String[] champs(String titre, String... libelles) {
        return page.champs(titre, libelles);
    }

    private static final String[] PROFIL = {"Nom", "Prénom", "Date de naissance (AAAA-MM-JJ)", "Adresse e-mail"};

    public Fenetre.Saisie connexion() {
        return page.formulaire("Connexion", "Se connecter", new String[]{"Adresse e-mail"}, new String[1], false, true);
    }

    public Fenetre.Saisie inscription() {
        return page.formulaire("Créer un compte", "Créer mon compte", PROFIL, new String[4], true, true);
    }

    public String[] profil(Utilisateur utilisateur) {
        String[] valeurs = {utilisateur.getNom(), utilisateur.getPrenom(),
                utilisateur.getDateNaissance().toString(), utilisateur.getEmail()};
        return page.formulaire("Modifier mon profil", "Enregistrer", PROFIL, valeurs, false, false).valeurs();
    }

    public char[] demanderMotDePasse() {
        return page.formulaire("Vérifier mon identité", "Supprimer mon compte",
                new String[0], new String[0], false, true).motDePasse();
    }

    public boolean confirmer(String question) {
        return page.confirmer(question);
    }

    public void afficherMessage(String message) {
        page.ligne(message);
    }
}
