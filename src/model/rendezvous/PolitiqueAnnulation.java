package model.rendezvous;

/** Contrat repris du diagramme UML. */
public interface PolitiqueAnnulation {
    void appliquer(RendezVous rendezVous);

    String getDescription();
}

