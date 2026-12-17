package model.rendezvous;

/**
 * US.P.S.8 : si le patient annule trop tard, le médecin est prévenu et peut le bloquer
 * jusqu'à une date qu'il choisit ; le patient peut contester.
 */
public class PolitiqueBlocage implements PolitiqueAnnulation {
    private final int delaiHeures;

    public PolitiqueBlocage(int delaiHeures) {
        if (delaiHeures < 0) {
            throw new IllegalArgumentException("Politique d'annulation invalide.");
        }
        this.delaiHeures = delaiHeures;
    }

    @Override
    public void appliquer(RendezVous rendezVous) {
        if (PolitiqueSeanceDue.estTardive(rendezVous, delaiHeures)) {
            rendezVous.signalerAnnulationTardive();
        }
    }

    @Override
    public String getDescription() {
        return "Annulation moins de " + delaiHeures + " h avant : le médecin pourra vous bloquer jusqu'à une date qu'il fixe"
                + " (blocage contestable).";
    }
}
