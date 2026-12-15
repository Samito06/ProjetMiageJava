import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import model.medical.Ordonnance;
import model.utilisateur.Pharmaceutique;

public class T {
    public static void main(String[] args) {
        // Une pharmacie
        Pharmaceutique p = new Pharmaceutique(UUID.randomUUID(), "Nguyen", "Dieu Anh",
                LocalDate.of(2000, 1, 1), "p@x.fr", "Pharmacie Capitole", "Toulouse");

        // US.PH1 : 1 Doliprane en stock, 0 Kardegic
        p.configurerMedicament("Doliprane", 1, List.of("Généraliste"));
        p.configurerMedicament("Kardegic", 0, List.of("Cardiologue"));

        // Une ordonnance avec les deux
        Ordonnance o = new Ordonnance();
        o.ajouterMedicament("Doliprane");
        o.ajouterMedicament("Kardegic");

        // US.PH2 : la pharmacie la retrouve par son numéro
        Ordonnance vue = p.consulterOrdonnance(o.getId());
        System.out.println("Voit : " + vue.getMedicaments());

        // US.PH3 : délivrer les deux → doit être refusé (Kardegic en rupture)
        try {
            p.delivrer(vue, List.of("Doliprane", "Kardegic"));
        } catch (IllegalArgumentException e) {
            System.out.println("Refus : " + e.getMessage());
        }

        // Délivrer seulement Doliprane → partiellement délivrée, stock baisse (US.PH4)
        p.delivrer(vue, List.of("Doliprane"));
        System.out.println("Partielle : " + vue.estPartiellementDelivree()
                + " / stock : " + p.getStock() + " / rupture : " + p.getMedicamentsEnRupture());

        // Réapprovisionner Kardegic puis le délivrer → délivrée
        p.configurerMedicament("Kardegic", 3, List.of("Cardiologue"));
        p.delivrer(vue, List.of("Kardegic"));
        System.out.println("Délivrée : " + vue.estDelivree());

        // Re-délivrer → doit être refusé
        try {
            p.delivrer(vue, List.of("Kardegic"));
        } catch (IllegalArgumentException e) {
            System.out.println("Refus : " + e.getMessage());
        }
    }
}