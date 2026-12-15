package model.utilisateur;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import model.paiement.Paiement;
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

    // ===== US.P.S+.5 : définir mes disponibilités =====
    // La liste des moments où le patient est libre (servira à la réservation semi-automatique)
    private final List<Disponibilite> disponibilites = new ArrayList<>();

    // Ajoute une disponibilité, sauf si elle chevauche une disponibilité déjà enregistrée
    public void ajouterDisponibilite(DayOfWeek jour, LocalTime debut, LocalTime fin) {
        Disponibilite nouvelle = new Disponibilite(jour, debut, fin); // le constructeur vérifie les heures
        for (Disponibilite existante : disponibilites) {
            if (existante.chevauche(nouvelle)) {
                throw new IllegalArgumentException("Cette disponibilité chevauche une autre : " + existante);
            }
        }
        disponibilites.add(nouvelle);
        // On trie par jour puis par heure de début, pour un affichage dans l'ordre de la semaine
        disponibilites.sort((a, b) -> {
            if (a.getJour() != b.getJour()) {
                return a.getJour().compareTo(b.getJour());
            }
            return a.getDebut().compareTo(b.getDebut());
        });
    }

    // Supprime la disponibilité numéro "numero" (1 = la première de la liste affichée)
    public void supprimerDisponibilite(int numero) {
        if (numero < 1 || numero > disponibilites.size()) {
            throw new IllegalArgumentException("Numéro de disponibilité inexistant.");
        }
        disponibilites.remove(numero - 1); // la liste commence à l'indice 0
    }

    // En lecture seule : on ne peut pas modifier la liste depuis l'extérieur
    public List<Disponibilite> consulterDisponibilites() {
        return Collections.unmodifiableList(disponibilites);
    }

    // ===== US.P.S+.2 : configurer mon compte (consentements) =====
    // Les consentements que le patient a DONNÉS. Au départ, aucun :
    // le RGPD impose que le patient dise "oui" lui-même (rien n'est coché par défaut).
    private final Set<Consentement> consentements = new HashSet<>();

    // Vrai si le patient a donné ce consentement
    public boolean aConsenti(Consentement consentement) {
        return consentements.contains(consentement);
    }

    // Le patient change d'avis : "oui" devient "non", et "non" devient "oui"
    public void changerConsentement(Consentement consentement) {
        if (consentement == null) {
            throw new IllegalArgumentException("Consentement inconnu.");
        }
        if (consentements.contains(consentement)) {
            consentements.remove(consentement);
        } else {
            consentements.add(consentement);
        }
    }

    // ===== US.P.S+.9 : paiement automatique =====
    // Le reste à charge (dépassements inclus) est payé depuis le compte du patient,
    // pour qu'il n'ait rien à avancer au cabinet.
    // Ici on garde la liste des montants déjà prélevés automatiquement.
    private final List<BigDecimal> paiementsAutomatiques = new ArrayList<>();

    // Calcule le reste à charge puis le prélève. Renvoie le montant prélevé (0 si rien à payer).
    // prixConsultation : ce que demande le médecin, dépassements d'honoraires compris
    // montantRembourse : ce que remboursent la sécu et la mutuelle
    public BigDecimal payerResteACharge(BigDecimal prixConsultation, BigDecimal montantRembourse, Paiement paiement) {
        // 1. Le patient doit avoir tout prévu pour qu'on paie à sa place
        if (!infosAdministrativesCompletes()) {
            throw new IllegalArgumentException("Renseignez d'abord vos informations administratives (IBAN, mutuelle, sécu).");
        }
        if (!aConsenti(Consentement.PAIEMENT_AUTOMATIQUE)) {
            throw new IllegalArgumentException("Vous n'avez pas autorisé le paiement automatique (menu 5, consentement 3).");
        }
        // 2. Les montants doivent avoir du sens
        if (prixConsultation == null || prixConsultation.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Le prix de la consultation doit être positif.");
        }
        if (montantRembourse == null || montantRembourse.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le remboursement ne peut pas être négatif.");
        }
        // 3. Reste à charge = prix - remboursement (jamais négatif)
        BigDecimal resteACharge = prixConsultation.subtract(montantRembourse);
        if (resteACharge.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO; // tout est remboursé : rien à prélever
        }
        // 4. On paie, puis on garde une trace du paiement
        paiement.payer(resteACharge);
        paiementsAutomatiques.add(resteACharge);
        return resteACharge;
    }

    // Le total déjà prélevé automatiquement (on additionne la liste)
    public BigDecimal totalPaiementsAutomatiques() {
        BigDecimal total = BigDecimal.ZERO;
        for (BigDecimal montant : paiementsAutomatiques) {
            total = total.add(montant);
        }
        return total;
    }

    public int nombrePaiementsAutomatiques() {
        return paiementsAutomatiques.size();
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
        // (les infos bancaires, les disponibilités et les consentements, eux, ne sont pas recopiés :
        //  ce sont des services santé+, et on ne garde pas de données inutiles)
        for (RendezVous rdv : consulterHistorique()) {
            patient.ajouterRendezVous(rdv);
        }
        return patient;
    }
}
