package model.utilisateur;

import java.time.LocalDate;
import java.util.UUID;

/** Patient abonné santé+ : il a accès aux services avancés. */
public class PatientSantePlus extends Patient {

    // Constructeur ajouté par Yoann : il transmet les infos à Patient puis à Utilisateur
    public PatientSantePlus(UUID id, String nom, String prenom, LocalDate dateNaissance, String email) {
        super(id, nom, prenom, dateNaissance, email);
    }

    // ===== US.P.S+.1 : arrêter l'abonnement santé+ =====
    // Le patient revient à un compte santé gratuit.
    // En Java, un objet ne peut pas changer de classe :
    // on renvoie donc un nouvel objet Patient, comme pour la souscription (US.P.S.7) mais à l'envers.
    public Patient resilierSantePlus() {
        System.out.println("Abonnement santé+ résilié. Vous repassez en compte santé (gratuit).");
        // le patient garde la même identité (id, nom, prénom, date de naissance, email)
        return new Patient(getId(), getNom(), getPrenom(), getDateNaissance(), getEmail());
    }
}
