package model.paiement;

import java.math.BigDecimal;

/** Contrat de paiement : implementation a definir ulterieurement. */
public interface Paiement {
    void payer(BigDecimal montant);
}

