package com.optimgov.logging.crypto;

/**
 * Interface pour les opérations cryptographiques.
 *
 * Défini le contrat pour hacher des données de manière sécurisée.
 *
 * Stratégie de sécurité:
 * - Hachage SHA-256 pour chaque log
 * - Chaînage des hashes: le hash précédent est inclus dans le suivant
 * - Si quelqu'un modifie UN log, toute la chaîne devient invalide
 *
 * Exemple:
 * Log 1: "User login" → hash = a7f3e2d1
 * Log 2: "Payment €500" → hash calculé avec previousHash=a7f3e2d1 → b9d4c5e8
 * Log 3: "Logout" → hash calculé avec previousHash=b9d4c5e8 → f1e2d3c4
 *
 * Si quelqu'un modifie Log 2 en "Payment €5000":
 * - Nouveau hash de Log 2 ≠ b9d4c5e8
 * - Log 3 ne peut plus être valide (son hash était basé sur b9d4c5e8)
 * → Audit détecte la fraude immédiatement!
 */
public interface CryptoEngine {

    /**
     * Hache une chaîne avec SHA-256.
     *
     * @param input la chaîne à hacher
     * @return le hash en hexadécimal (64 caractères pour SHA-256)
     * @throws CryptoException si le hachage échoue
     */
    String hash(String input) throws CryptoException;
}