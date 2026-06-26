package com.optimgov.logging.merkle;

import com.optimgov.logging.crypto.CryptoEngine;
import com.optimgov.logging.crypto.CryptoException;
import com.optimgov.logging.crypto.SHA256CryptoEngine;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

/**
 * Preuve d'inclusion dans l'arbre Merkle.
 *
 * Permet de vérifier qu'un log spécifique n'a pas changé
 * sans besoin de recalculer l'arbre entier.
 *
 * Exemple:
 * Pour vérifier le log #100:
 * - Avoir: contentHash du log #100
 * - Avoir: sibling hash (log #101)
 * - Avoir: parent hash (logs #100-#101)
 * - Avoir: autre parent hash (logs #96-#99)
 * - ... jusqu'à root
 *
 * Chemin = ~log(n) hashes au lieu de n hashes!
 */
@Slf4j
@Data
@Builder
@AllArgsConstructor
public class MerkleProof {

    /** Index du log à vérifier */
    private int logIndex;

    /** Hash du log original */
    private String logHash;

    /** Chemin de hashes pour atteindre la racine */
    private List<ProofNode> path;

    /** Hash final attendu (root) */
    private String expectedRootHash;

    @Builder.Default
    private CryptoEngine cryptoEngine = new SHA256CryptoEngine();

    /**
     * Représente un nœud dans le chemin de preuve.
     */
    @Data
    @Builder
    @AllArgsConstructor
    public static class ProofNode {
        /** Hash du sibling */
        String siblingHash;
        /** Position: LEFT ou RIGHT */
        Position position;

        public enum Position {
            LEFT, RIGHT
        }
    }

    /**
     * Vérifie que le hash du log n'a pas changé.
     *
     * @param logHash le hash actuel du log
     * @return true si la preuve est valide
     */
    public boolean verify(String logHash) throws CryptoException {
        if (!this.logHash.equals(logHash)) {
            log.warn("Hash du log ne correspond pas! Expected: {}, Got: {}",
                    this.logHash.substring(0, 8) + "...",
                    logHash.substring(0, 8) + "...");
            return false;
        }

        // Remonter le chemin jusqu'à la racine
        String currentHash = logHash;

        for (ProofNode node : path) {
            String combined = node.position == ProofNode.Position.LEFT
                    ? node.siblingHash + currentHash
                    : currentHash + node.siblingHash;

            currentHash = cryptoEngine.hash(combined);
            log.debug("Combinaison: {} + {} → {}",
                    node.siblingHash.substring(0, 8),
                    (node.position == ProofNode.Position.LEFT ? "right" : "left"),
                    currentHash.substring(0, 8) + "...");
        }

        boolean valid = currentHash.equals(expectedRootHash);

        if (valid) {
            log.info("✅ Preuve valide pour log #{}! Root: {}",
                    logIndex,
                    currentHash.substring(0, 8) + "...");
        } else {
            log.error("❌ Preuve INVALIDE pour log #{}! Expected: {}, Got: {}",
                    logIndex,
                    expectedRootHash.substring(0, 8) + "...",
                    currentHash.substring(0, 8) + "...");
        }

        return valid;
    }
}
