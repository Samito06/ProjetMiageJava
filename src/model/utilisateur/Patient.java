package model.utilisateur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import model.paiement.Paiement;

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
        return new PatientSantePlus(getId(), getNom(), getPrenom(), getDateNaissance(), getEmail());
    }
}
