package controller;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.CancellationException;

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
            var saisie = vue.connexion();
            String email = saisie.valeurs()[0];
            char[] motDePasse = saisie.motDePasse();
            try {
                return Utilisateur.seConnecter(email, motDePasse, stockage);
            } finally {
                Arrays.fill(motDePasse, '\0');
            }
        } catch (NoSuchElementException | CancellationException erreur) {
            return null;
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
                vue.afficherMessage("Choix invalide.");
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
                    vue.afficherMessage("Choix invalide.");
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
        } catch (NoSuchElementException | CancellationException erreur) {
            return false;
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (IOException | IllegalStateException erreur) {
            vue.afficherMessage("Impossible de terminer la suppression : " + erreur.getMessage());
        }
        return false;
    }

    private void modifierProfil(Utilisateur utilisateur) {
        try {
            String[] profil = vue.profil(utilisateur);
            utilisateur.modifierProfil(profil[0], profil[1], LocalDate.parse(profil[2].strip()), profil[3], stockage);
        } catch (DateTimeParseException erreur) {
            vue.afficherMessage("Date invalide. Utilise le format AAAA-MM-JJ.");
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (NoSuchElementException | CancellationException erreur) {
            return;
        } catch (IOException erreur) {
            vue.afficherMessage("Impossible d’enregistrer le profil : " + erreur.getMessage());
        }
    }

    public void inscrire() {
        try {
            var saisie = vue.inscription();
            String[] valeurs = saisie.valeurs();
            try {
                Role role = switch (valeurs[4]) {
                    case "1" -> Role.PATIENT;
                    case "2" -> Role.MEDECIN;
                    case "3" -> Role.PHARMACEUTIQUE;
                    case "4" -> Role.MODERATEUR;
                    default -> throw new IllegalArgumentException("Type de compte inconnu.");
                };
                Utilisateur.inscrire(valeurs[0], valeurs[1], LocalDate.parse(valeurs[2].strip()),
                        valeurs[3], role, saisie.motDePasse(), stockage);
            } finally {
                Arrays.fill(saisie.motDePasse(), '\0');
            }
            vue.afficherMessage("Compte créé.");
        } catch (DateTimeParseException erreur) {
            vue.afficherMessage("Date invalide. Utilise le format AAAA-MM-JJ.");
        } catch (IllegalArgumentException erreur) {
            vue.afficherMessage(erreur.getMessage());
        } catch (NoSuchElementException | CancellationException erreur) {
            return;
        } catch (IOException | IllegalStateException erreur) {
            vue.afficherMessage("Impossible d’enregistrer le compte : " + erreur.getMessage());
        }
    }
}

