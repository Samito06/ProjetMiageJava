package model.utilisateur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import model.paiement.Paiement;
import model.medical.Ordonnance;
import model.rendezvous.RendezVous;

/** Patient santé (compte gratuit). */
public class Patient extends Utilisateur {

    // Constructeur ajouté par Yoann : il transmet les infos à Utilisateur
    public Patient(UUID id, String nom, String prenom, LocalDate dateNaissance, String email) {
        super(id, nom, prenom, dateNaissance, email);
    }

    // prix de l'abonnement santé+ (BigDecimal pour l'argent)
    public static final BigDecimal PRIX_SANTE_PLUS = new BigDecimal("4.99");

    // US.P.S.7 : le patient paie, puis devient un patient santé+
    public PatientSantePlus souscrireSantePlus(Paiement paiement) {
        paiement.payer(PRIX_SANTE_PLUS);   // si le paiement échoue, ça s'arrête ici
        System.out.println("Vous êtes maintenant santé+");
        // le nouveau patient santé+ garde la même identité (id, nom, prénom, date de naissance, email)
        PatientSantePlus patientSantePlus = new PatientSantePlus(getId(), getNom(), getPrenom(), getDateNaissance(), getEmail());
        transmettreConsentements(patientSantePlus);
        // ... et garde aussi son historique de rendez-vous
        for (RendezVous rdv : rendezVous) {
            patientSantePlus.ajouterRendezVous(rdv);
        }
        return patientSantePlus;
    }

    @Override
    public String consulterDonneesPersonnelles() {
        StringBuilder donnees = new StringBuilder(super.consulterDonneesPersonnelles());
        donnees.append("\nRendez-vous\n");
        for (RendezVous rdv : consulterHistorique()) {
            donnees.append("- ").append(rdv).append(" | Montant payé : ").append(rdv.getMontantPaye())
                    .append(" EUR | Montant dû : ").append(rdv.getMontantDu()).append(" EUR\n");
        }
        donnees.append("\nOrdonnances\n");
        for (Ordonnance ordonnance : Ordonnance.toutes()) {
            if (getId().equals(ordonnance.getIdPatient())) {
                donnees.append("- Ordonnance ").append(ordonnance.getId())
                        .append(" du ").append(ordonnance.getDate())
                        .append(" (code : ").append(ordonnance.getCode()).append(")\n");
                donnees.append("  Médicaments : ").append(ordonnance.getMedicaments()).append('\n');
                donnees.append("  Médicaments délivrés : ").append(ordonnance.getMedicamentsDelivres()).append('\n');
                donnees.append("  Spécialistes : ").append(ordonnance.getSpecialistes()).append('\n');
                donnees.append("  Analyses : ").append(ordonnance.getAnalyses()).append('\n');
                donnees.append("  Résultats : ").append(ordonnance.getResultatsAnalyses()).append('\n');
            }
        }
        return donnees.toString();
    }

    // ===== US.P.S.6 : historique des rendez-vous =====
    // La liste de tous les rendez-vous du patient (vide au départ)
    private final List<RendezVous> rendezVous = new ArrayList<>();

    // Ajoute un rendez-vous à l'historique (appelée par la prise de rendez-vous, US.P.S.4)
    public void ajouterRendezVous(RendezVous rdv) {
        if (rdv == null) {
            throw new IllegalArgumentException("Le rendez-vous ne peut pas être vide.");
        }
        rendezVous.add(rdv);
        // On garde l'historique trié par date, du plus ancien au plus récent
        rendezVous.sort((a, b) -> a.getCreneau().getDebut().compareTo(b.getCreneau().getDebut()));
    }

    // Renvoie l'historique en lecture seule :
    // on peut le lire, mais personne ne peut le modifier depuis l'extérieur
    public List<RendezVous> consulterHistorique() {
        return Collections.unmodifiableList(rendezVous);
    }

    // Nombre de rendez-vous dans l'historique
    public int nombreRendezVous() {
        return rendezVous.size();
    }
}
