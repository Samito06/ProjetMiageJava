package model.utilisateur;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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
    // RGPD : on ne demande que l'IBAN et la mutuelle, et seulement si le patient est d'accord.
    // On ne garde pas le numéro de sécurité sociale : la carte Vitale suffit en consultation.
    // "private" : personne en dehors de la classe ne peut lire ces données sensibles directement
    private String coordonneesBancaires; // l'IBAN du patient
    private String mutuelle;             // le nom de sa mutuelle

    // L'IBAN sert au paiement automatique (US.P.S+.9)
    public void enregistrerIban(String iban) {
        if (!ibanValide(iban)) {
            throw new IllegalArgumentException("IBAN invalide : il doit commencer par FR et faire 27 caractères.");
        }
        this.coordonneesBancaires = iban.replace(" ", "").toUpperCase(); // sans les espaces
    }

    public void effacerIban() {
        this.coordonneesBancaires = null;
    }

    // La mutuelle sert au remboursement complémentaire
    public void enregistrerMutuelle(String mutuelle) {
        if (mutuelle == null || mutuelle.isBlank()) {
            throw new IllegalArgumentException("Le nom de la mutuelle est vide.");
        }
        this.mutuelle = mutuelle.trim();
    }

    public void effacerMutuelle() {
        this.mutuelle = null;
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

    @Override
    public String consulterDonneesPersonnelles() {
        return super.consulterDonneesPersonnelles()
                + "\nInformations administratives\n"
                + "Mutuelle : " + (mutuelle == null ? "non renseignée" : mutuelle) + "\n"
                + "IBAN : " + getIbanMasque() + "\n"
                + "Disponibilités : " + disponibilites + "\n";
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
        if (coordonneesBancaires == null) {
            throw new IllegalArgumentException("Renseignez d'abord votre IBAN (menu 1).");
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
        transmettreConsentements(patient);
        // Le patient garde aussi son historique de rendez-vous.
        for (RendezVous rdv : consulterHistorique()) {
            patient.ajouterRendezVous(rdv);
        }
        return patient;
    }
}
