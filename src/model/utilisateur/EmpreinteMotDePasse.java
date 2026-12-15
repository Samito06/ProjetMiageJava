package model.utilisateur;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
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
        byte[] hash = calculerHash(motDePasse, sel);
        Base64.Encoder base64 = Base64.getEncoder();
        return "pbkdf2-sha256$" + ITERATIONS + "$" + base64.encodeToString(sel)
                + "$" + base64.encodeToString(hash);
    }

    static boolean verifier(char[] motDePasse, String empreinte) {
        String[] parties = empreinte.split("\\$", -1);
        if (parties.length != 4 || !parties[0].equals("pbkdf2-sha256")
                || !parties[1].equals(Integer.toString(ITERATIONS))) {
            throw new IllegalStateException("Le format du mot de passe enregistré est invalide.");
        }

        try {
            Base64.Decoder base64 = Base64.getDecoder();
            byte[] sel = base64.decode(parties[2]);
            byte[] hashEnregistre = base64.decode(parties[3]);
            if (sel.length != 16 || hashEnregistre.length != 32) {
                throw new IllegalStateException("Le format du mot de passe enregistré est invalide.");
            }
            // Réutiliser le sel du compte permet de retrouver son empreinte.
            byte[] hashSaisi = calculerHash(motDePasse, sel);
            return MessageDigest.isEqual(hashSaisi, hashEnregistre);
        } catch (IllegalArgumentException erreur) {
            throw new IllegalStateException("Le format du mot de passe enregistré est invalide.", erreur);
        }
    }

    private static byte[] calculerHash(char[] motDePasse, byte[] sel) {
        PBEKeySpec spec = new PBEKeySpec(motDePasse, sel, ITERATIONS, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException erreur) {
            throw new IllegalStateException("Impossible de préparer le mot de passe.", erreur);
        } finally {
            spec.clearPassword();
        }
    }
}
