package model.utilisateur;

/** Patient abonné santé+ : il a accès aux services avancés. */
public class PatientSantePlus extends Patient {

    // ===== US.P.S+.1 : arrêter l'abonnement santé+ =====
    // Le patient revient à un compte santé gratuit.
    // En Java, un objet ne peut pas changer de classe :
    // on renvoie donc un nouvel objet Patient, comme pour la souscription (US.P.S.7) mais à l'envers.
    public Patient resilierSantePlus() {
        System.out.println("Abonnement santé+ résilié. Vous repassez en compte santé (gratuit).");
        // TODO quand Utilisateur sera rempli (Yoann) : recopier id, nom, email
        // et l'historique des rendez-vous dans le nouveau Patient
        return new Patient();
    }
}
