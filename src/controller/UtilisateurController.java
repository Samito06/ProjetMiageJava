package controller;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;

import model.utilisateur.Consentement;
import model.utilisateur.Utilisateur;
import model.utilisateur.Utilisateur.Role;
import persistence.JsonStorage;
import view.AccueilView;

public class UtilisateurController {
    private final AccueilView vue;
    private final JsonStorage stockage;

    public UtilisateurController(AccueilView vue, JsonStorage stockage) {
        this.vue = vue;
        this.stockage = stockage;
    }

    public Utilisateur seConnecter() {
        try {
            String email = vue.demanderTexte("Adresse e-mail");
            char[] motDePasse = vue.demanderMotDePasse();
            try {
                return Utilisateur.seConnecter(email, motDePasse, stockage);
            } finally {
                Arrays.fill(motDePasse, '\0');
            }
        } catch (NoSuchElementException erreur) {
            vue.afficherMessage("Connexion interrompue.");
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (IOException | IllegalStateException erreur) {
            vue.afficherMessage("Connexion indisponible : " + erreur.getMessage());
        }
        return null;
    }

    // Renvoie true si le compte a été supprimé et que la session doit se terminer.
    public boolean ouvrirConfigurationCompte(Utilisateur utilisateur) {
        while (true) {
            String choix = vue.demanderChoixConfigurationCompte(utilisateur);
            if (choix.equals("0") || choix.isEmpty()) {
                return false;
            }
            if (choix.equals("1")) {
                modifierProfil(utilisateur);
            } else if (choix.equals("2")) {
                if (supprimerCompte(utilisateur)) {
                    return true;
                }
            } else if (choix.equals("3")) {
                ouvrirDonneesPersonnelles(utilisateur);
            } else {
                vue.afficherMessage("Choix invalide. Saisis un nombre de 0 à 3.");
            }
        }
    }

    private void ouvrirDonneesPersonnelles(Utilisateur utilisateur) {
        while (true) {
            String choix = vue.demanderChoixDonneesPersonnelles();
            switch (choix) {
                case "0":
                    return;
                case "1":
                    vue.afficherMessage(utilisateur.consulterDonneesPersonnelles());
                    break;
                case "2":
                    try {
                        vue.afficherMessage("Export enregistré dans " + stockage.exporterDonneesPersonnelles(utilisateur));
                    } catch (IOException erreur) {
                        vue.afficherMessage("Impossible d’exporter les données : " + erreur.getMessage());
                    }
                    break;
                case "3":
                    ouvrirConsentements(utilisateur);
                    break;
                default:
                    vue.afficherMessage("Choix invalide. Saisis un nombre de 0 à 3.");
            }
        }
    }

    private void ouvrirConsentements(Utilisateur utilisateur) {
        List<Consentement> proposes = utilisateur.consentementsProposes();
        while (true) {
            String choix = vue.demanderChoixConsentement(utilisateur, proposes);
            if (choix.equals("0")) {
                return;
            }
            try {
                int numero = Integer.parseInt(choix);
                if (numero < 1 || numero > proposes.size()) {
                    vue.afficherMessage("Numéro de consentement inexistant.");
                } else {
                    changerConsentement(utilisateur, proposes.get(numero - 1));
                }
            } catch (NumberFormatException erreur) {
                vue.afficherMessage("Saisis le numéro d’un consentement ou 0 pour revenir.");
            }
        }
    }

    public void changerConsentement(Utilisateur utilisateur, Consentement consentement) {
        boolean nouveauChoix = !utilisateur.aConsenti(consentement);
        try {
            utilisateur.modifierConsentement(consentement, nouveauChoix, stockage);
            vue.afficherMessage(nouveauChoix ? "Consentement donné." : "Consentement retiré.");
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible d’enregistrer le consentement : " + erreur.getMessage());
        }
    }

    private boolean supprimerCompte(Utilisateur utilisateur) {
        try {
            if (!vue.confirmerSuppressionCompte()) {
                vue.afficherMessage("Suppression annulée.");
                return false;
            }
            char[] motDePasse = vue.demanderMotDePasse();
            try {
                utilisateur.supprimerCompte(motDePasse, stockage);
            } finally {
                Arrays.fill(motDePasse, '\0');
            }
            vue.afficherMessage("Compte supprimé. Demande d’effacement enregistrée.");
            return true;
        } catch (NoSuchElementException erreur) {
            vue.afficherMessage("Suppression interrompue.");
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (IOException | IllegalStateException erreur) {
            vue.afficherMessage("Impossible de terminer la suppression : " + erreur.getMessage());
        }
        return false;
    }

    private void modifierProfil(Utilisateur utilisateur) {
        try {
            vue.afficherMessage("Laisse un champ vide pour garder sa valeur actuelle.");
            String nom = demanderNouvelleValeur("Nom", utilisateur.getNom());
            String prenom = demanderNouvelleValeur("Prénom", utilisateur.getPrenom());
            String date = demanderNouvelleValeur("Date de naissance (AAAA-MM-JJ)",
                    utilisateur.getDateNaissance().toString());
            String email = demanderNouvelleValeur("Adresse e-mail", utilisateur.getEmail());

            utilisateur.modifierProfil(nom, prenom, LocalDate.parse(date), email, stockage);
            vue.afficherMessage("Profil mis à jour.");
        } catch (DateTimeParseException erreur) {
            vue.afficherMessage("Date invalide. Utilise le format AAAA-MM-JJ.");
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (NoSuchElementException erreur) {
            vue.afficherMessage("Modification interrompue.");
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible d’enregistrer le profil : " + erreur.getMessage());
        }
    }

    private String demanderNouvelleValeur(String libelle, String valeurActuelle) {
        String saisie = vue.demanderTexte(libelle + " [" + valeurActuelle + "]").strip();
        if (saisie.isEmpty()) {
            return valeurActuelle;
        }
        return saisie;
    }

    public void inscrire() {
        try {
            String nom = vue.demanderTexte("Nom");
            String prenom = vue.demanderTexte("Prénom");
            LocalDate naissance = LocalDate.parse(vue.demanderTexte("Date de naissance (AAAA-MM-JJ)").strip());
            String email = vue.demanderTexte("Adresse e-mail");
            String choix = vue.demanderTexte("Rôle (1. Patient, 2. Médecin, 3. Pharmaceutique, 4. Modérateur)").strip();
            Role role;
            if (choix.equals("1")) {
                role = Role.PATIENT;
            } else if (choix.equals("2")) {
                role = Role.MEDECIN;
            } else if (choix.equals("3")) {
                role = Role.PHARMACEUTIQUE;
            } else if (choix.equals("4")) {
                role = Role.MODERATEUR;
            } else {
                throw new IllegalArgumentException(
                        "Choisis 1 pour patient, 2 pour médecin, 3 pour pharmaceutique ou 4 pour modérateur.");
            }
            char[] motDePasse = vue.demanderMotDePasse();
            try {
                Utilisateur.inscrire(nom, prenom, naissance, email, role, motDePasse, stockage);
            } finally {
                Arrays.fill(motDePasse, '\0');
            }
            vue.afficherMessage("Compte créé.");
        } catch (DateTimeParseException erreur) {
            vue.afficherMessage("Date invalide. Utilise le format AAAA-MM-JJ.");
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (NoSuchElementException erreur) {
            vue.afficherMessage("Inscription interrompue.");
        } catch (IOException | IllegalStateException erreur) {
            vue.afficherMessage("Impossible d’enregistrer le compte : " + erreur.getMessage());
        }
    }
}

