package model.utilisateur;

import java.math.BigDecimal;
import model.paiement.Paiement;

public class Patient extends Utilisateur {

    // prix de l'abonnement santé+ (BigDecimal pour l'argent)
    public static final BigDecimal PRIX_SANTE_PLUS = new BigDecimal("4.99");

    // US.P.S.7 : le patient paie, puis devient un patient santé+
    public PatientSantePlus souscrireSantePlus(Paiement paiement) {
        paiement.payer(PRIX_SANTE_PLUS);   // si le paiement échoue, ça s'arrête ici
        System.out.println("Vous êtes maintenant santé+");
        return new PatientSantePlus();     // le nouveau patient santé+
    }
}