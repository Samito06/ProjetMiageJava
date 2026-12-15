package model.utilisateur;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Calcule la valeur du mot de passe à sauvegarder. */
final class EmpreinteMotDePasse {
    private static final int ITERATIONS = 600_000;

    private EmpreinteMotDePasse() {
    }

    static String calculer(char[] motDePasse) {
        byte[] sel = new byte[16];
        new SecureRandom().nextBytes(sel);
        PBEKeySpec spec = new PBEKeySpec(motDePasse, sel, ITERATIONS, 256);
        try {
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            Base64.Encoder base64 = Base64.getEncoder();
            return "pbkdf2-sha256$" + ITERATIONS + "$" + base64.encodeToString(sel)
                    + "$" + base64.encodeToString(hash);
        } catch (GeneralSecurityException erreur) {
            throw new IllegalStateException("Impossible de préparer le mot de passe.", erreur);
        } finally {
            spec.clearPassword();
        }
    }
}
