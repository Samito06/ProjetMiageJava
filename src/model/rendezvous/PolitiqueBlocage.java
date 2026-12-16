package model.rendezvous;

/**
 * US.P.S.8 : si le patient annule trop tard, le médecin le bloque :
 * le patient ne peut plus reprendre rendez-vous avec ce médecin.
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
            rendezVous.rendreBloquant();
        }
    }

    @Override
    public String getDescription() {
        return "Annulation moins de " + delaiHeures + " h avant : vous ne pourrez plus prendre rendez-vous avec ce médecin.";
    }
}
