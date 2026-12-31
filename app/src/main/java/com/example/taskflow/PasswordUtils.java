package com.example.taskflow;

import android.util.Base64;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Utilitaire de hachage et de vérification des mots de passe avec PBKDF2.
 * Utilise PBKDF2WithHmacSHA256 (120 000 itérations) avec un sel aléatoire individuel,
 * tout en conservant la compatibilité avec les anciens hash PBKDF2WithHmacSHA1.
 */
public class PasswordUtils {

    private static final String ALGORITHM_MODERN = "PBKDF2WithHmacSHA256";
    private static final String ALGORITHM_LEGACY = "PBKDF2WithHmacSHA1";
    private static final int ITERATIONS_MODERN = 120000;
    private static final int SALT_LENGTH_BYTES = 16;
    private static final int KEY_LENGTH_BITS = 256;

    /**
     * Hache un mot de passe en clair avec PBKDF2-HMAC-SHA256 et un sel aléatoire.
     * Format stocké : "algorithme:iterations:selBase64:hashBase64"
     */
    public static String hashPassword(String password) {
        byte[] salt = generateSalt();
        String algorithm = resolveSupportedAlgorithm();
        byte[] hash = pbkdf2(algorithm, password.toCharArray(), salt, ITERATIONS_MODERN, KEY_LENGTH_BITS);

        String saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP);
        String hashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP);

        return algorithm + ":" + ITERATIONS_MODERN + ":" + saltBase64 + ":" + hashBase64;
    }

    /**
     * Vérifie si un mot de passe en clair correspond au hash stocké en base.
     * Supporte le format moderne (4 parties) et l'ancien format (3 parties).
     */
    public static boolean verifyPassword(String password, String storedHash) {
        if (password == null || storedHash == null) {
            return false;
        }

        String[] parts = storedHash.split(":");
        try {
            String algorithm;
            int iterations;
            byte[] salt;
            byte[] expectedHash;

            if (parts.length == 4) {
                // Format moderne : algorithme:iterations:selBase64:hashBase64
                algorithm = parts[0];
                iterations = Integer.parseInt(parts[1]);
                salt = Base64.decode(parts[2], Base64.NO_WRAP);
                expectedHash = Base64.decode(parts[3], Base64.NO_WRAP);
            } else if (parts.length == 3) {
                // Ancien format (étape 2) : iterations:selBase64:hashBase64 avec HmacSHA1
                algorithm = ALGORITHM_LEGACY;
                iterations = Integer.parseInt(parts[0]);
                salt = Base64.decode(parts[1], Base64.NO_WRAP);
                expectedHash = Base64.decode(parts[2], Base64.NO_WRAP);
            } else {
                return false;
            }

            byte[] actualHash = pbkdf2(algorithm, password.toCharArray(), salt, iterations, expectedHash.length * 8);
            // Comparaison en temps constant pour éviter les attaques temporelles
            return MessageDigest.isEqual(expectedHash, actualHash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static String resolveSupportedAlgorithm() {
        try {
            SecretKeyFactory.getInstance(ALGORITHM_MODERN);
            return ALGORITHM_MODERN;
        } catch (NoSuchAlgorithmException e) {
            // Repli uniquement pour les appareils API 24-25 ne disposant pas de HmacSHA256
            return ALGORITHM_LEGACY;
        }
    }

    private static byte[] generateSalt() {
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[SALT_LENGTH_BYTES];
        random.nextBytes(salt);
        return salt;
    }

    private static byte[] pbkdf2(String algorithm, char[] password, byte[] salt, int iterations, int keyLengthBits) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, keyLengthBits);
            SecretKeyFactory factory = SecretKeyFactory.getInstance(algorithm);
            return factory.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Erreur lors du hachage PBKDF2 du mot de passe", e);
        }
    }
}
