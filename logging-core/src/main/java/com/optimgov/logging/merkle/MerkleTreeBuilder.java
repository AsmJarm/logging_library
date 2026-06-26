package com.optimgov.logging.merkle;

import com.optimgov.logging.crypto.CryptoEngine;
import com.optimgov.logging.crypto.CryptoException;
import com.optimgov.logging.crypto.SHA256CryptoEngine;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

/**
 * Constructeur d'arbre Merkle binaire.
 *
 * Algorithme:
 * 1. Créer des feuilles pour chaque log (contentHash)
 * 2. Combiner pair par pair (hash(left + right))
 * 3. Répéter jusqu'à une seule racine
 * 4. Si nombre impair, le dernier nœud monte directement
 */
@Slf4j
public class MerkleTreeBuilder {

    private final CryptoEngine cryptoEngine;

    public MerkleTreeBuilder() {
        this.cryptoEngine = new SHA256CryptoEngine();
    }

    /**
     * Construit un arbre Merkle à partir d'une liste de contentHash.
     *
     * @param contentHashes liste des hashes des logs (feuilles)
     * @return racine de l'arbre
     */
    public MerkleTreeNode buildTree(List<String> contentHashes) throws CryptoException {
        if (contentHashes == null || contentHashes.isEmpty()) {
            throw new IllegalArgumentException("Les hashes ne peuvent pas être vides");
        }

        log.info("Construction de l'arbre Merkle avec {} logs", contentHashes.size());

        // Étape 1: Créer les feuilles
        List<MerkleTreeNode> currentLevel = new ArrayList<>();
        for (int i = 0; i < contentHashes.size(); i++) {
            String hash = contentHashes.get(i);
            MerkleTreeNode leaf = MerkleTreeNode.leaf(hash, i);
            currentLevel.add(leaf);
            log.debug("Feuille {} créée: {}", i, hash.substring(0, 8) + "...");
        }

        // Étape 2: Construire l'arbre de bas en haut
        int level = 1;
        while (currentLevel.size() > 1) {
            List<MerkleTreeNode> nextLevel = new ArrayList<>();

            // Combiner les nœuds pair par pair
            for (int i = 0; i < currentLevel.size(); i += 2) {
                MerkleTreeNode left = currentLevel.get(i);
                MerkleTreeNode right = (i + 1 < currentLevel.size())
                        ? currentLevel.get(i + 1)
                        : null;

                if (right == null) {
                    // Nombre impair: le dernier nœud monte directement
                    left.setLevel(level);
                    nextLevel.add(left);
                    log.debug("Nœud impair monte au niveau {}", level);
                } else {
                    // Combiner left + right
                    String combinedHash = combineHashes(left.getHash(), right.getHash());
                    MerkleTreeNode parent = MerkleTreeNode.internal(left, right, combinedHash, level);
                    nextLevel.add(parent);
                    log.debug("Nœud parent créé au niveau {}: {}", level, combinedHash.substring(0, 8) + "...");
                }
            }

            currentLevel = nextLevel;
            level++;
        }

        MerkleTreeNode root = currentLevel.get(0);
        log.info("Arbre Merkle construit. Root hash: {}", root.getHash());
        log.info("Hauteur de l'arbre: {}", root.getLevel());

        return root;
    }

    /**
     * Combine deux hashes: Hash(left_hash + right_hash).
     */
    private String combineHashes(String leftHash, String rightHash) throws CryptoException {
        String combined = leftHash + rightHash;
        return cryptoEngine.hash(combined);
    }

    /**
     * Retourne toutes les feuilles d'un arbre.
     */
    public List<MerkleTreeNode> getLeaves(MerkleTreeNode root) {
        List<MerkleTreeNode> leaves = new ArrayList<>();
        collectLeaves(root, leaves);
        return leaves;
    }

    private void collectLeaves(MerkleTreeNode node, List<MerkleTreeNode> leaves) {
        if (node.isLeaf()) {
            leaves.add(node);
        } else {
            if (node.getLeft() != null) collectLeaves(node.getLeft(), leaves);
            if (node.getRight() != null) collectLeaves(node.getRight(), leaves);
        }
    }
}
