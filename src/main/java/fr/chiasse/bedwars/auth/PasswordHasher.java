package fr.chiasse.bedwars.auth;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Hachage des mots de passe du mode crack.
 *
 * PBKDF2-HMAC-SHA256 avec un sel aleatoire par compte : le mot de passe en
 * clair n'est jamais ecrit sur disque.
 */
public final class PasswordHasher {

    public static final int DEFAULT_ITERATIONS = 120_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    /** Resultat pret a etre stocke dans auth.yml. */
    public record Hashed(String salt, String hash, int iterations) {
    }

    public static Hashed hash(String password) {
        return hash(password, DEFAULT_ITERATIONS);
    }

    public static Hashed hash(String password, int iterations) {
        if (password == null) {
            password = "";
        }
        int rounds = Math.max(10_000, iterations);
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] key = derive(password, salt, rounds, KEY_BITS);
        return new Hashed(Base64.getEncoder().encodeToString(salt),
                Base64.getEncoder().encodeToString(key), rounds);
    }

    /** Verifie un mot de passe ; toute donnee invalide renvoie false. */
    public static boolean verify(String password, String saltBase64, String hashBase64, int iterations) {
        if (password == null || saltBase64 == null || hashBase64 == null) {
            return false;
        }
        try {
            byte[] salt = Base64.getDecoder().decode(saltBase64);
            byte[] expected = Base64.getDecoder().decode(hashBase64);
            if (expected.length == 0) {
                return false;
            }
            byte[] actual = derive(password, salt, Math.max(10_000, iterations), expected.length * 8);
            return MessageDigest.isEqual(expected, actual);
        } catch (RuntimeException exception) {
            return false;
        }
    }

    private static byte[] derive(String password, byte[] salt, int iterations, int bits) {
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, bits);
            try {
                return factory.generateSecret(spec).getEncoded();
            } finally {
                spec.clearPassword();
            }
        } catch (Exception exception) {
            // PBKDF2WithHmacSHA256 est garanti par la JVM ; repli defensif.
            throw new IllegalStateException("Hachage indisponible", exception);
        }
    }
}
