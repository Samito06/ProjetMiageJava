package model.utilisateur;

import java.time.LocalDate;
import java.util.UUID;

import model.rendezvous.RendezVous;

/** Patient abonné santé+ : il a accès aux services avancés. */
public class PatientSantePlus extends Patient {

    // Constructeur ajouté par Yoann : il transmet les infos à Patient puis à Utilisateur
    public PatientSantePlus(UUID id, String nom, String prenom, LocalDate dateNaissance, String email) {
        super(id, nom, prenom, dateNaissance, email);
    }

    // ===== US.P.S+.8 : informations administratives =====
    // "private" : personne en dehors de la classe ne peut lire ces données sensibles directement
    private String coordonneesBancaires; // l'IBAN du patient
    private String mutuelle;             // le nom de sa mutuelle
    private String numeroSecu;           // son numéro de sécurité sociale

    // Le patient renseigne ses infos pour ne plus rien apporter en consultation
    public void renseignerInfosAdministratives(String coordonneesBancaires, String mutuelle, String numeroSecu) {
        // 1. On vérifie chaque information AVANT de l'enregistrer
        if (!ibanValide(coordonneesBancaires)) {
            throw new IllegalArgumentException("IBAN invalide : il doit commencer par FR et faire 27 caractères.");
        }
        if (mutuelle == null || mutuelle.isBlank()) {
            throw new IllegalArgumentException("Le nom de la mutuelle est obligatoire.");
        }
        if (!numeroSecuValide(numeroSecu)) {
            throw new IllegalArgumentException("Numéro de sécurité sociale invalide : 15 chiffres attendus.");
        }

        // 2. Tout est bon : on enregistre (sans les espaces)
        this.coordonneesBancaires = coordonneesBancaires.replace(" ", "").toUpperCase();
        this.mutuelle = mutuelle.trim();
        this.numeroSecu = numeroSecu.replace(" ", "");
        System.out.println("Informations administratives enregistrées.");
    }

    // Vrai si le patient a tout rempli (servira pour le paiement automatique, US.P.S+.9)
    public boolean infosAdministrativesCompletes() {
        return coordonneesBancaires != null && mutuelle != null && numeroSecu != null;
    }

    // ----- Vérifications (private : elles ne servent qu'à l'intérieur de la classe) -----

    // Un IBAN français : "FR" + 25 caractères, soit 27 au total
    private boolean ibanValide(String iban) {
        if (iban == null) {
            return false;
        }
        String sansEspaces = iban.replace(" ", "").toUpperCase(); // "fr76..." est accepté aussi
        return sansEspaces.startsWith("FR") && sansEspaces.length() == 27;
    }

    // Un numéro de sécu : exactement 15 chiffres
    private boolean numeroSecuValide(String numero) {
        if (numero == null) {
            return false;
        }
        String sansEspaces = numero.replace(" ", "");
        if (sansEspaces.length() != 15) {
            return false;
        }
        // On vérifie que chaque caractère est un chiffre
        for (char c : sansEspaces.toCharArray()) {
            if (!Character.isDigit(c)) {
                return false;
            }
        }
        return true;
    }

    // ----- Getters -----

    public String getMutuelle() {
        return mutuelle;
    }

    // On n'affiche jamais l'IBAN complet : seulement les 4 derniers caractères (protection des données)
    public String getIbanMasque() {
        if (coordonneesBancaires == null) {
            return "non renseigné";
        }
        return "FR** **** **** " + coordonneesBancaires.substring(coordonneesBancaires.length() - 4);
    }

    // Pareil pour le numéro de sécu : on masque le milieu
    public String getNumeroSecuMasque() {
        if (numeroSecu == null) {
            return "non renseigné";
        }
        return numeroSecu.substring(0, 1) + " ** ** ** *** " + numeroSecu.substring(13);
    }

    // ===== US.P.S+.1 : arrêter l'abonnement santé+ =====
    // Le patient revient à un compte santé gratuit.
    // En Java, un objet ne peut pas changer de classe :
    // on renvoie donc un nouvel objet Patient, comme pour la souscription (US.P.S.7) mais à l'envers.
    public Patient resilierSantePlus() {
        System.out.println("Abonnement santé+ résilié. Vous repassez en compte santé (gratuit).");
        // le patient garde la même identité (id, nom, prénom, date de naissance, email)
        Patient patient = new Patient(getId(), getNom(), getPrenom(), getDateNaissance(), getEmail());
        // ... et garde aussi son historique de rendez-vous
        // (les infos bancaires, elles, ne sont pas recopiées : on ne garde pas de données inutiles)
        for (RendezVous rdv : consulterHistorique()) {
            patient.ajouterRendezVous(rdv);
        }
        return patient;
    }
}
