package model.paiement;
import java.math.BigDecimal;

public class PaiementSimule implements Paiement{
    @Override
    public void payer(BigDecimal montant) {
        // on refuse montant vide, nul ou négatif
        if(montant == null || montant.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Montant invalide");
        }
        System.out.println("Paiement simulé de "+ montant+ " €");
    }   
}
