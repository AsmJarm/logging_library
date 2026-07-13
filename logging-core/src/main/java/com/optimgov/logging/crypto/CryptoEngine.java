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