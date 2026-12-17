package view;

import java.io.Console;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

import model.rendezvous.Creneau;
import model.specialite.Specialite;
import model.utilisateur.Consentement;
import model.utilisateur.Medecin;
import model.utilisateur.Pharmaceutique;
import model.utilisateur.Utilisateur;
import model.utilisateur.Moderateur;

/** Vue console : affiche les messages et recueille les saisies. */
public class AccueilView {
    private final Scanner clavier;
    private final Console console = System.console();

    public AccueilView(Scanner clavier) {
        this.clavier = clavier;
    }

    public String demanderChoix() {
        System.out.println();
        System.out.println("=== DoctoPasLibre ===");
        System.out.println("1. Creer un compte");
        System.out.println("2. Se connecter");
        System.out.println("3. Consulter les médecins à proximité");
        System.out.println("4. Prendre rendez-vous");
        System.out.println("5. Consulter les spécialités");
        System.out.println("6. Consulter la fiche d'un médecin");
        System.out.println("7. Espace laboratoire d'analyses (dépôt de résultats)");
        System.out.println("0. Quitter");
        return lireChoix();
    }

    public String demanderChoixEspacePersonnel(Utilisateur utilisateur) {
        System.out.println();
        System.out.println("=== Espace personnel ===");
        System.out.println("Bienvenue " + utilisateur.getPrenom() + " " + utilisateur.getNom() + " !");
        System.out.println("1. Configuration du compte");
        System.out.println("2. Se déconnecter");
        if (utilisateur instanceof Medecin) {
            System.out.println("3. Gérer mes spécialités");
            System.out.println("4. Fournir un diplôme ou une certification");
            System.out.println("5. Définir mes disponibilités");
            System.out.println("6. Définir mes honoraires");
            System.out.println("7. Rédiger une ordonnance");
            System.out.println("8. Renseigner l'adresse et la position du cabinet");
            System.out.println("9. Mes résultats d'analyses");
            System.out.println("10. Consulter mon agenda");
            System.out.println("11. Annulations tardives et blocages");
            System.out.println("12. Statut de validation / Contester un refus");
        }
        System.out.println("0. Quitter");
        return lireChoix();
    }

    public void afficherCatalogueSpecialites(List<String> specialites) {
        System.out.println();
        System.out.println("=== Spécialités proposées ===");
        for (String specialite : specialites) {
            System.out.println("- " + specialite);
        }
    }

    public void afficherMedecinProche(Medecin medecin, double distance, Creneau creneau) {
        System.out.printf(Locale.FRANCE, "Dr %s %s à %.1f km%s. Prochain créneau libre : %s%n", medecin.getPrenom(),
                medecin.getNom(), distance, medecin.getAdresseCabinet() == null ? "" : " (" + medecin.getAdresseCabinet() + ")",
                creneau);
    }

    public void afficherEnteteFicheMedecin(Medecin medecin) {
        System.out.println();
        System.out.println("=== Fiche médecin ===");
        System.out.println("Dr " + medecin.getPrenom() + " " + medecin.getNom());
        if (medecin.getAdresseCabinet() != null) {
            System.out.println("Cabinet : " + medecin.getAdresseCabinet());
        }
        if (medecin.getSpecialites().isEmpty()) {
            System.out.println("Aucune spécialité renseignée.");
        }
    }

    public void afficherSpecialiteFiche(Specialite specialite, Creneau prochain) {
        System.out.println("- " + specialite.getLibelle());
        String honoraires = "non renseignés";
        if (specialite.getHonoraires() != null) {
            honoraires = specialite.getHonoraires().toPlainString() + " €";
        }
        System.out.println("  Honoraires : " + honoraires);
        if (prochain == null) {
            System.out.println("  Aucun créneau libre à venir.");
        } else {
            System.out.println("  Prochain créneau libre : " + prochain);
        }
    }

    public String demanderChoixConfigurationCompte(Utilisateur utilisateur) {
        System.out.println();
        System.out.println("=== Configuration du compte ===");
        System.out.println("Nom : " + utilisateur.getNom());
        System.out.println("Prénom : " + utilisateur.getPrenom());
        System.out.println("Date de naissance : " + utilisateur.getDateNaissance());
        System.out.println("Adresse e-mail : " + utilisateur.getEmail());
        if (utilisateur instanceof Medecin) {
            System.out.println("Profil : médecin");
        } else if (utilisateur instanceof Pharmaceutique) {
            System.out.println("Profil : pharmaceutique");
        } else if (utilisateur instanceof Moderateur) {
            System.out.println("Profil : modérateur");
        } else {
            System.out.println("Profil : patient");
        }
        System.out.println("1. Modifier mes informations personnelles");
        System.out.println("2. Supprimer mon compte et demander l’effacement de mes données");
        System.out.println("3. Données personnelles et consentements");
        System.out.println("0. Retour");
        return lireChoix();
    }

    public String demanderChoixDonneesPersonnelles() {
        System.out.println();
        System.out.println("=== Données personnelles et consentements ===");
        System.out.println("1. Consulter mes données");
        System.out.println("2. Exporter mes données");
        System.out.println("3. Modifier mes consentements");
        System.out.println("0. Retour");
        return lireChoix();
    }

    public String demanderChoixConsentement(Utilisateur utilisateur, List<Consentement> proposes) {
        System.out.println();
        System.out.println("=== Mes consentements ===");
        for (int i = 0; i < proposes.size(); i++) {
            Consentement consentement = proposes.get(i);
            String etat = utilisateur.aConsenti(consentement) ? "oui" : "non";
            System.out.println((i + 1) + ". " + consentement.getDescription() + " [" + etat + "]");
        }
        System.out.println("Choisis un numéro pour donner ou retirer le consentement.");
        System.out.println("0. Retour");
        return lireChoix();
    }

    public boolean confirmerSuppressionCompte() {
        System.out.println("La suppression du compte est définitive et ferme ta session.");
        System.out.println("Les données associées feront l’objet d’une demande d’effacement à traiter.");
        return demanderTexte("Tape SUPPRIMER pour confirmer, ou appuie sur Entrée pour annuler")
                .strip().equals("SUPPRIMER");
    }

    // US.M.01
    public String demanderChoixSpecialites(List<Specialite> specialites) {
        System.out.println();
        System.out.println("=== Mes spécialités ===");
        if (specialites.isEmpty()) {
            System.out.println("Vous n'êtes référencé dans aucune spécialité.");
        } else {
            for (Specialite specialite : specialites) {
                System.out.println("- " + specialite.getLibelle());
            }
        }
        System.out.println("1. Ajouter une spécialité");
        System.out.println("2. Retirer une spécialité");
        System.out.println("0. Retour");
        return lireChoix();
    }

    public void afficherListeNumerotee(String titre, List<String> elements) {
        System.out.println();
        System.out.println(titre + " :");
        for (int i = 0; i < elements.size(); i++) {
            System.out.println((i + 1) + ". " + elements.get(i));
        }
        System.out.println("0. Annuler");
    }

    private String lireChoix() {
        return lireChoix("Votre choix");
    }

    private String lireChoix(String libelle) {
        try {
            return demanderTexte(libelle).strip();
        } catch (NoSuchElementException erreur) {
            return "0";
        }
    }

    public String demanderTexte(String libelle) {
        String saisie;
        if (console != null) {
            saisie = console.readLine("%s : ", libelle);
        } else {
            System.out.print(libelle + " : ");
            saisie = clavier.hasNextLine() ? clavier.nextLine() : null;
        }
        if (saisie == null) {
            throw new NoSuchElementException();
        }
        return saisie;
    }

    public char[] demanderMotDePasse() {
        if (console == null) {
            return demanderTexte("Mot de passe (saisie visible)").toCharArray();
        }
        char[] saisie = console.readPassword("Mot de passe : ");
        if (saisie == null) {
            throw new NoSuchElementException();
        }
        return saisie;
    }

    public void afficherMessage(String message) {
        System.out.println(message);
    }
}

