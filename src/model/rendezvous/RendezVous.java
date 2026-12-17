package model.rendezvous;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Un rendez-vous entre un patient et un médecin (voir UML).
 * On garde les identifiants (UUID) du patient et du médecin pour pouvoir sauvegarder le rendez-vous
 * dans un fichier, et le nom du médecin pour l'affichage.
 */
public class RendezVous {
    private final UUID id;
    private final UUID idPatient;
    private final UUID idMedecin;
    private final String nomMedecin;
    private final String specialite;
    private final Creneau creneau;
    private final String motif;
    private StatutRdv statut;

    // US.P.S+.9 : ce que le patient a déjà payé pour ce rendez-vous (0 au départ)
    private BigDecimal montantPaye = BigDecimal.ZERO;
    // US.P.S.8 : conséquences d'une annulation tardive
    private BigDecimal montantDu = BigDecimal.ZERO; // séance due à payer
    // Le blocage est décidé par le médecin, avec une date de fin, et le patient peut le contester.
    private boolean aDecider = false;               // annulation tardive signalée au médecin
    private LocalDate bloqueJusquau;                // null : patient non bloqué
    private boolean conteste = false;               // le patient conteste le blocage

    // US.P.S.4 : nouveau rendez-vous pris par le patient
    public RendezVous(UUID idPatient, UUID idMedecin, String nomMedecin, String specialite,
                      Creneau creneau, String motif) {
        this(UUID.randomUUID(), idPatient, idMedecin, nomMedecin, specialite, creneau, motif, StatutRdv.CONFIRME);
        if (!creneau.estAVenir()) {
            throw new IllegalArgumentException("On ne peut pas prendre un rendez-vous dans le passé.");
        }
    }

    // Constructeur complet : utilisé aussi pour relire un rendez-vous depuis le fichier
    public RendezVous(UUID id, UUID idPatient, UUID idMedecin, String nomMedecin, String specialite,
                      Creneau creneau, String motif, StatutRdv statut) {
        if (idPatient == null || idMedecin == null || creneau == null || statut == null) {
            throw new IllegalArgumentException("Rendez-vous incomplet.");
        }
        if (specialite == null || specialite.isBlank()) {
            throw new IllegalArgumentException("Choisissez une spécialité.");
        }
        if (motif == null || motif.isBlank()) {
            throw new IllegalArgumentException("Le motif de la consultation est obligatoire.");
        }
        this.id = id;
        this.idPatient = idPatient;
        this.idMedecin = idMedecin;
        this.nomMedecin = nomMedecin;
        this.specialite = specialite;
        this.creneau = creneau;
        this.motif = motif.strip();
        this.statut = statut;
    }

    // ===== US.P.S.5 : annuler un rendez-vous =====
    public void annuler() {
        if (statut != StatutRdv.CONFIRME && statut != StatutRdv.PROPOSE) {
            throw new IllegalArgumentException("Ce rendez-vous ne peut plus être annulé.");
        }
        if (!creneau.estAVenir()) {
            throw new IllegalArgumentException("Ce rendez-vous est déjà passé.");
        }
        statut = StatutRdv.ANNULE;
    }

    // Vrai si le rendez-vous est confirmé et pas encore passé
    public boolean estAVenir() {
        return statut == StatutRdv.CONFIRME && creneau.estAVenir();
    }

    // Vrai si le rendez-vous occupe le créneau (un rendez-vous annulé libère le créneau)
    public boolean occupe(Creneau autre) {
        return statut != StatutRdv.ANNULE && creneau.chevauche(autre);
    }

    // ===== US.P.S.8 : appelées par la politique d'annulation du médecin =====
    public void rendreSeanceDue(BigDecimal montant) {
        this.montantDu = montant;
    }

    // Annulation tardive : le médecin est prévenu et décide lui-même du blocage.
    public void signalerAnnulationTardive() {
        aDecider = true;
    }

    // Décision du médecin : bloquer jusqu'à une date (dans le futur), ou ne pas bloquer (null).
    public void deciderBlocage(LocalDate jusquau) {
        if (jusquau != null && !jusquau.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La date de fin du blocage doit être dans le futur.");
        }
        bloqueJusquau = jusquau;
        aDecider = false;
        conteste = false;
    }

    // Le patient conteste : le médecin devra réexaminer sa décision.
    public void contester() {
        if (!estBloquant()) {
            throw new IllegalArgumentException("Aucun blocage en cours à contester.");
        }
        conteste = true;
    }

    // Le patient règle la séance due : il n'y a plus rien à payer
    public void reglerSeanceDue() {
        montantPaye = montantPaye.add(montantDu);
        montantDu = BigDecimal.ZERO;
    }

    // ===== US.P.S+.9 : le reste à charge a été payé automatiquement =====
    public void enregistrerPaiement(BigDecimal montant) {
        montantPaye = montantPaye.add(montant);
    }

    // Pour relire depuis le fichier
    public void restaurerPaiements(BigDecimal montantPaye, BigDecimal montantDu) {
        this.montantPaye = montantPaye;
        this.montantDu = montantDu;
    }

    public void restaurerBlocage(boolean aDecider, LocalDate bloqueJusquau, boolean conteste) {
        this.aDecider = aDecider;
        this.bloqueJusquau = bloqueJusquau;
        this.conteste = conteste;
    }

    // ----- Getters -----
    public UUID getId() {
        return id;
    }

    public UUID getIdPatient() {
        return idPatient;
    }

    public UUID getIdMedecin() {
        return idMedecin;
    }

    public String getNomMedecin() {
        return nomMedecin;
    }

    public String getSpecialite() {
        return specialite;
    }

    public Creneau getCreneau() {
        return creneau;
    }

    public String getMotif() {
        return motif;
    }

    public StatutRdv getStatut() {
        return statut;
    }

    public BigDecimal getMontantPaye() {
        return montantPaye;
    }

    public BigDecimal getMontantDu() {
        return montantDu;
    }

    // Bloqué tant que la date de fin n'est pas dépassée
    public boolean estBloquant() {
        return bloqueJusquau != null && !LocalDate.now().isAfter(bloqueJusquau);
    }

    public LocalDate getBloqueJusquau() {
        return bloqueJusquau;
    }

    public boolean estADecider() {
        return aDecider;
    }

    public boolean estConteste() {
        return conteste;
    }

    // Pour l'affichage : "lundi 21/12/2026 de 09:00 à 09:30 - Dr Martin (Cardiologue) - Douleur - CONFIRME"
    @Override
    public String toString() {
        return creneau + " - Dr " + nomMedecin + " (" + specialite + ") - " + motif + " - " + statut;
    }
}
