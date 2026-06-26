package com.optimgov.logging.merkle;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Représente un nœud dans l'arbre Merkle binaire.
 *
 * Chaque nœud contient:
 * - hash: hash SHA-256 du contenu (feuille) ou du hash combiné (interne)
 * - index: position dans l'arbre (0 = root)
 * - left, right: enfants
 * - parent: parent
 * - level: profondeur dans l'arbre (0 = feuilles)
 */
@Slf4j
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerkleTreeNode {

    /** Hash SHA-256 du nœud (64 caractères hex) */
    private String hash;

    /** Index du nœud dans l'arbre */
    private int index;

    /** Enfant gauche */
    private MerkleTreeNode left;

    /** Enfant droit */
    private MerkleTreeNode right;

    /** Parent */
    private MerkleTreeNode parent;

    /** Profondeur: 0 = feuilles, augmente vers la racine */
    private int level;

    /**
     * Crée un nœud feuille (pour un log).
     */
    public static MerkleTreeNode leaf(String hash, int index) {
        return MerkleTreeNode.builder()
                .hash(hash)
                .index(index)
                .level(0)
                .build();
    }

    /**
     * Crée un nœud interne (combinaison de deux enfants).
     */
    public static MerkleTreeNode internal(MerkleTreeNode left, MerkleTreeNode right,
                                          String combinedHash, int level) {
        MerkleTreeNode node = MerkleTreeNode.builder()
                .hash(combinedHash)
                .left(left)
                .right(right)
                .level(level)
                .build();

        left.setParent(node);
        right.setParent(node);

        return node;
    }

    /**
     * Vérifie si c'est une feuille.
     */
    public boolean isLeaf() {
        return left == null && right == null;
    }

    /**
     * Vérifie si c'est la racine.
     */
    public boolean isRoot() {
        return parent == null;
    }

    /**
     * Retourne le sibling (frère/sœur).
     */
    public MerkleTreeNode getSibling() {
        if (parent == null) return null;

        return this.equals(parent.left) ? parent.right : parent.left;
    }

    @Override
    public String toString() {
        return String.format("MerkleNode(hash=%s, level=%d, isLeaf=%b, isRoot=%b)",
                hash.substring(0, 8) + "...",
                level,
                isLeaf(),
                isRoot());
    }
}
