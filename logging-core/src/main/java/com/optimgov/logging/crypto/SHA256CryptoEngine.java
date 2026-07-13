package com.optimgov.logging.crypto;
import java.security.MessageDigest;
/**
 * Moteur cryptographique simplifié: SHA-256 hachage uniquement.
 *
 * Responsable du:
 * - Hachage SHA-256 de contenu (déterministe, toujours le même résultat).
 *
 * Chaque hash dépend du précédent → si quelqu'un modifie un log, toute la chaîne
 * devient invalide.
 */
public class SHA256CryptoEngine implements CryptoEngine {

    /** Nom de l'algorithme de hachage utilisé, tel qu'attendu par {@link MessageDigest#getInstance(String)}. */
    private static final String HASH_ALGORITHM = "SHA-256";

    /**
     * Hache une chaîne avec SHA-256.
     *
     * Déterministe: même input = même hash toujours.
     * Irréversible: impossible de retrouver l'input à partir du hash.
     *
     * @param input la chaîne à hacher
     * @return le hash en hexadécimal (64 caractères pour SHA-256)
     * @throws CryptoException si le hachage échoue
     */
    @Override
    public String hash(String input) throws CryptoException {
        try {
            if (input == null) {
                throw new IllegalArgumentException("Input ne peut pas être null");
            }

            MessageDigest digest = MessageDigest.getInstance(HASH_ALGORITHM);
            byte[] hashBytes = digest.digest(input.getBytes());
            return bytesToHex(hashBytes);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new CryptoException("Hachage SHA-256 échoué", e);
        }
    }
    /**
     * Convertit des bytes en hexadécimal lisible.
     *
     * Exemple: [0xA7, 0xF3, 0xE2] → "a7f3e2"
     *
     * @param bytes les bytes à convertir
     * @return la chaîne en hexadécimal (lowercase)
     */
    private static String bytesToHex(byte[] bytes) {
        StringBuilder hexString = new StringBuilder();
        for (byte b : bytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }
}



