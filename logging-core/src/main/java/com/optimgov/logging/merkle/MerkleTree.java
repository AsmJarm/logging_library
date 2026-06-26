package com.optimgov.logging.merkle;

import com.optimgov.logging.crypto.CryptoException;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

/**
 * Facade pour l'arbre Merkle binaire.
 *
 * Interface simple pour:
 * - Construire l'arbre
 * - Générer des preuves
 * - Vérifier l'intégrité
 */
@Slf4j
@Data
public class MerkleTree {

    private MerkleTreeNode root;
    private MerkleTreeBuilder builder;
    private List<MerkleTreeNode> leaves;

    public MerkleTree() {
        this.builder = new MerkleTreeBuilder();
    }

    /**
     * Construit l'arbre à partir d'une liste de contentHash.
     */
    public void build(List<String> contentHashes) throws CryptoException {
        this.root = builder.buildTree(contentHashes);
        this.leaves = builder.getLeaves(root);
        log.info("Arbre Merkle construit avec {} feuilles", leaves.size());
    }

    /**
     * Génère une preuve pour un log spécifique.
     */
    public MerkleProof generateProof(int logIndex) {
        if (logIndex >= leaves.size()) {
            throw new IllegalArgumentException("Log index out of bounds: " + logIndex);
        }

        MerkleTreeNode leaf = leaves.get(logIndex);
        List<MerkleProof.ProofNode> path = new ArrayList<>();

        // Remonter l'arbre jusqu'à la racine
        MerkleTreeNode current = leaf;
        while (!current.isRoot()) {
            MerkleTreeNode sibling = current.getSibling();

            MerkleProof.ProofNode.Position position =
                    current.equals(current.getParent().getLeft())
                            ? MerkleProof.ProofNode.Position.RIGHT
                            : MerkleProof.ProofNode.Position.LEFT;

            path.add(MerkleProof.ProofNode.builder()
                    .siblingHash(sibling.getHash())
                    .position(position)
                    .build());

            current = current.getParent();
        }

        log.info("Preuve générée pour log #{} (chemin: {} nœuds)",
                logIndex, path.size());

        return MerkleProof.builder()
                .logIndex(logIndex)
                .logHash(leaf.getHash())
                .path(path)
                .expectedRootHash(root.getHash())
                .build();
    }

    /**
     * Retourne le hash de la racine (l'empreinte de tous les logs).
     */
    public String getRootHash() {
        return root != null ? root.getHash() : null;
    }
}
