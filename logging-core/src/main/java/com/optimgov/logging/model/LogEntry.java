package com.optimgov.logging.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Représente une entrée de log auditée et immuable.
 *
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
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LogEntry {

    // ============ IDENTIFIANT ============
    private String id;

    // ============ HORODATAGE ============
    private long timestamp;                      // Local (nanosecondes)
    private String rfc3161Timestamp;             // Certified (RFC 3161 - peut-être null initialement)
    private String timestampToken;               // Token du TSA (RFC 3161)

    // ============ CONTENU ============
    private String level;
    private String source;
    private String message;

    // ============ INTÉGRITÉ - CHAÎNAGE ============
    private String previousHash;                 // Hash de l'entrée N-1 (chaînage linéaire)
    private String contentHash;                  // Hash SHA-256 de cette entrée

    // ============ INTÉGRITÉ - MERKLE TREE ============
    private String merkleRoot;                   // Racine du Merkle tree (peut-être null)
    private String merkleProof;                  // Chemin: leaf → merkleRoot (peut-être null)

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
                "%s|%d|%s|%s|%s|%s|%s",
                this.id,
                this.timestamp,
                this.level,
                this.source,
                this.message,
                this.previousHash,
                this.rfc3161Timestamp != null ? this.rfc3161Timestamp : "null"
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
     * Retourne une représentation lisible du log.
     *
     * Exemple:
     * [INFO] 2025-03-31T12:34:56Z (RFC3161) com.example.auth: User logged in
     *   Hash: a7f3e2d1... | Merkle: f1e2d3c4... | Chain: b9d4c5e8...
     */
    @Override
    public String toString() {
        String shortHash = this.contentHash != null ? this.contentHash.substring(0, 8) : "pending";
        String shortMerkle = this.merkleRoot != null ? this.merkleRoot.substring(0, 8) : "none";
        String shortChain = this.previousHash != null ? this.previousHash.substring(0, 8) : "first";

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