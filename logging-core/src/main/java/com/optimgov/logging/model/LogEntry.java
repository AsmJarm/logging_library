package com.optimgov.logging.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Représente une entrée de log auditée et immuable.
 * Champs:
 * - id: Identifiant unique (UUID)
 * - timestamp: Horodatage en nanosecondes (local)
 * - rfc3161Timestamp: Horodatage certifié (RFC 3161 - TSA)
 * - level: Niveau du log (INFO, WARN, ERROR, DEBUG)
 * - source: Classe/composant source
 * - message: Message du log
 * - contentHash: Hash SHA-256 de cette entrée
 * - previousHash: Hash de l'entrée précédente (chaînage simple)
 * - merkleRoot: Racine Merkle tree (pour vérification d'intégrité)
 * - merkleProof: Preuve Merkle (chemin vers la racine)
 *
 * Stratégie d'intégrité:
 * 1. Chaînage simple: previousHash relie les logs sequentiellement
 * 2. Merkle tree: construit une arborescence pour détecter modifications globales
 * 3. RFC 3161: timestamp tiers pour non-repudiation temporelle
 *
 * @author Asmae Jarmouni
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LogEntry {
    // ============ IDENTIFIANT ============
    /** Identifiant unique du log (UUID). */
    private String id;

    // ============ HORODATAGE ============
    /** Horodatage local en nanosecondes ({@link System#nanoTime()}). */
    private long timestamp;
    /** Horodatage certifié par un TSA (RFC 3161), peut être {@code null} si non obtenu. */
    private String rfc3161Timestamp;
    /** Token du TSA prouvant l'horodatage RFC 3161, peut être {@code null}. */
    private String timestampToken;
    // ============ CONTENU ============
    /** Niveau du log (ex: INFO, WARN, ERROR). */
    private String level;
    /** Classe ou composant source du log (ex: "AUTH", "com.example.app"). */
    private String source;
    /** Message du log. */
    private String message;

    // ============ INTÉGRITÉ - CHAÎNAGE ============
    /** Hash de l'entrée précédente (N-1) ; {@code null} pour le tout premier log de la chaîne. */
    private String previousHash;
    /** Hash SHA-256 de cette entrée, calculé à partir de {@link #toHashableString()}. */
    private String contentHash;

    // ============ INTÉGRITÉ - MERKLE TREE ============
    /** Racine du Merkle tree au moment de l'écriture de ce log, peut être {@code null}. */
    private String merkleRoot;
    /** Preuve d'inclusion Merkle sérialisée (chemin de la feuille vers {@link #merkleRoot}), peut être {@code null}. */
    private String merkleProof;

    /**
     * Retourne le contenu hashable de cette entrée.
     *
     * Format hashable (pour SHA-256):
     * id|timestamp|level|source|message|previousHash|rfc3161Timestamp
     *
     * Exemple:
     * "550e8400-e29b-41d4-a716-446655440000|1711900800000000000|INFO|com.example.auth|User logged in|null|2025-03-31T12:34:56.123Z"
     *
     * Cette chaîne est déterministe: même contenu = même résultat toujours.
     * Elle est indépendante de merkleRoot et merkleProof (calculés après).
     *
     * @return la chaîne à hacher avec SHA-256
     */
    public String toHashableString() {
        return String.format(
                "%s|%d|%s|%s|%s|%s",
                this.id,
                this.timestamp,
                this.level,
                this.source,
                this.message,
                this.previousHash
        );
    }

    /**
     * Retourne le contenu à hacher POUR LE MERKLE TREE.
     *
     * Le Merkle tree utilise une représentation légèrement différente
     * pour permettre la vérification d'intégrité hiérarchique.
     *
     * Format: id|contentHash|merkleProof
     *
     * Note: On utilise contentHash (déjà calculé), pas toHashableString().
     *
     * @return la chaîne à hacher pour construire le Merkle tree
     */
    public String toMerkleString() {
        return String.format(
                "%s|%s|%s",
                this.id,
                this.contentHash,
                this.merkleProof != null ? this.merkleProof : "null"
        );
    }

    /**
     * Tronque un hash en toute sécurité pour l'affichage (8 premiers caractères).
     * Ne lève jamais d'exception, même si le hash est null ou plus court que 8 caractères.
     *
     * @param hash le hash à tronquer, peut être {@code null}
     * @param fallback valeur retournée si {@code hash} est {@code null} ou vide
     * @return les 8 premiers caractères de {@code hash}, ou {@code fallback}
     */
    private static String shortHash(String hash, String fallback) {
        if (hash == null || hash.isEmpty()) {
            return fallback;
        }
        return hash.length() >= 8 ? hash.substring(0, 8) : hash;
    }

    /**
     * Retourne une représentation lisible du log.
     *
     * Exemple:
     * [INFO] 2025-03-31T12:34:56Z (RFC3161) com.example.auth: User logged in
     *   Hash: a7f3e2d1... | Merkle: f1e2d3c4... | Chain: b9d4c5e8...
     *
     * @return la représentation lisible de ce log
     */
    @Override
    public String toString() {
        String shortHash = shortHash(this.contentHash, "pending");
        String shortMerkle = shortHash(this.merkleRoot, "none");
        String shortChain = shortHash(this.previousHash, "first");

        return String.format(
                "[%s] %s %s: %s%n  Hash: %s... | Merkle: %s... | Chain: %s...",
                this.level,
                this.rfc3161Timestamp != null ? this.rfc3161Timestamp : this.timestamp,
                this.source,
                this.message,
                shortHash,
                shortMerkle,
                shortChain
        );
    }
}