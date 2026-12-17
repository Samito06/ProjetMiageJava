package model.rendezvous;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * US.P.S.8 : si le patient annule trop tard, la séance est due (il doit la payer).
 * Exemple : annulation moins de 24 h avant -> 30 € à payer.
 */
public class PolitiqueSeanceDue implements PolitiqueAnnulation {
    private final int delaiHeures;
    private final BigDecimal montant;

    public PolitiqueSeanceDue(int delaiHeures, BigDecimal montant) {
        if (delaiHeures < 0 || montant == null || montant.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Politique d'annulation invalide.");
        }
        this.delaiHeures = delaiHeures;
        this.montant = montant;
    }

    @Override
    public void appliquer(RendezVous rendezVous) {
        if (estTardive(rendezVous, delaiHeures)) {
            rendezVous.rendreSeanceDue(montant);
            rendezVous.signalerAnnulationTardive(); // le médecin décide aussi d'un éventuel blocage
        }
    }

    @Override
    public String getDescription() {
        return "Annulation moins de " + delaiHeures + " h avant : la séance de " + montant + " € est due,"
                + " et le médecin pourra vous bloquer jusqu'à une date qu'il fixe (blocage contestable).";
    }

    // Vrai si on annule moins de "delaiHeures" heures avant le début du rendez-vous
    // (méthode "static" : elle sert aussi à PolitiqueBlocage)
    static boolean estTardive(RendezVous rendezVous, int delaiHeures) {
        Duration avantLeRdv = Duration.between(LocalDateTime.now(), rendezVous.getCreneau().getDebut());
        return avantLeRdv.toHours() < delaiHeures;
    }
}
