package com.optimgov.logging.merkle;

import com.optimgov.logging.crypto.CryptoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests pour MerkleProof.
 *
 * Vérifie que les preuves d'intégrité fonctionnent correctement.
 */
@DisplayName("Merkle Proof Tests")
class MerkleProofTest {

    private MerkleTreeBuilder builder;

    @BeforeEach
    void setUp() {
        builder = new MerkleTreeBuilder();
    }

    // ============================================================
    // TEST 1: Preuve valide pour log #0 (cas simple 2 logs)
    // ============================================================

    @Test
    @DisplayName("Preuve valide: log #0 dans arbre à 2 logs")
    void testValidProofForFirstLog() throws CryptoException {
        String hash1 = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        String hash2 = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";

        MerkleTreeNode root = builder.buildTree(Arrays.asList(hash1, hash2));

        // Générer preuve pour log #0
        MerkleProof proof = generateProofManual(root, 0);

        // Vérifier avec le hash original
        assertTrue(proof.verify(hash1), "Preuve doit être valide avec hash original");
    }

    // ============================================================
    // TEST 2: Preuve invalide si hash modifié
    // ============================================================

    @Test
    @DisplayName("Preuve invalide si hash du log modifié")
    void testInvalidProofIfHashModified() throws CryptoException {
        String hash1 = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        String hash2 = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";

        MerkleTreeNode root = builder.buildTree(Arrays.asList(hash1, hash2));
        MerkleProof proof = generateProofManual(root, 0);

        // Vérifier avec un hash modifié
        String modifiedHash = "cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc";
        assertFalse(proof.verify(modifiedHash),
                "Preuve doit être invalide avec hash modifié");
    }

    // ============================================================
    // TEST 3: Preuve valide pour log #1 (cas simple 2 logs)
    // ============================================================

    @Test
    @DisplayName("Preuve valide: log #1 dans arbre à 2 logs")
    void testValidProofForSecondLog() throws CryptoException {
        String hash1 = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        String hash2 = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";

        MerkleTreeNode root = builder.buildTree(Arrays.asList(hash1, hash2));
        MerkleProof proof = generateProofManual(root, 1);

        assertTrue(proof.verify(hash2), "Preuve doit être valide pour log #1");
    }

    // ============================================================
    // TEST 4: Preuve valide pour tous les logs dans arbre à 4 logs
    // ============================================================

    @Test
    @DisplayName("Preuves valides pour tous les logs (4 logs)")
    void testAllProofsValidInFourLogsTree() throws CryptoException {
        List<String> hashes = Arrays.asList(
                "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
                "cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc",
                "dddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddd"
        );

        MerkleTreeNode root = builder.buildTree(hashes);

        // Vérifier chaque log
        for (int i = 0; i < hashes.size(); i++) {
            MerkleProof proof = generateProofManual(root, i);
            assertTrue(proof.verify(hashes.get(i)),
                    "Preuve doit être valide pour log #" + i);
        }
    }

    // ============================================================
    // TEST 5: Chemin de preuve correct (longueur)
    // ============================================================

    @Test
    @DisplayName("Longueur du chemin de preuve = log(n)")
    void testProofPathLengthIsLogN() throws CryptoException {
        // Arbre avec 8 logs (2^3)
        List<String> hashes = new java.util.ArrayList<>();
        for (int i = 0; i < 8; i++) {
            hashes.add(String.format("%064d", i));
        }

        MerkleTreeNode root = builder.buildTree(hashes);

        // Pour 8 logs, chemin doit avoir ~3 nœuds (log2(8) = 3)
        MerkleProof proof = generateProofManual(root, 0);

        assertEquals(3, proof.getPath().size(),
                "Chemin pour 8 logs doit avoir 3 nœuds");
    }

    // ============================================================
    // TEST 6: Deux preuves différentes pour deux logs différents
    // ============================================================

    @Test
    @DisplayName("Deux logs différents = deux preuves différentes")
    void testDifferentLogsHaveDifferentProofs() throws CryptoException {
        String hash1 = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        String hash2 = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";
        String hash3 = "cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc";
        String hash4 = "dddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddd";

        MerkleTreeNode root = builder.buildTree(Arrays.asList(hash1, hash2, hash3, hash4));

        MerkleProof proof1 = generateProofManual(root, 0);
        MerkleProof proof2 = generateProofManual(root, 1);

        assertNotEquals(proof1.getLogHash(), proof2.getLogHash(),
                "Deux logs différents doivent avoir des hashes différents");
    }

    // ============================================================
    // HELPER: Générer une preuve manuellement
    // ============================================================

    /**
     * Génère une preuve pour un log spécifique.
     * (Helper pour simplifier les tests)
     */
    private MerkleProof generateProofManual(MerkleTreeNode root, int logIndex) {
        List<MerkleTreeNode> leaves = builder.getLeaves(root);
        MerkleTreeNode leaf = leaves.get(logIndex);

        java.util.List<MerkleProof.ProofNode> path = new java.util.ArrayList<>();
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

        return MerkleProof.builder()
                .logIndex(logIndex)
                .logHash(leaf.getHash())
                .path(path)
                .expectedRootHash(root.getHash())
                .build();
    }
}