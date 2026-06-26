package com.optimgov.logging.merkle;

import com.optimgov.logging.crypto.CryptoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests pour MerkleTreeBuilder.
 *
 * Vérifie la construction correcte de l'arbre Merkle binaire.
 */
@DisplayName("Merkle Tree Builder Tests")
class MerkleTreeBuilderTest {

    private MerkleTreeBuilder builder;

    @BeforeEach
    void setUp() {
        builder = new MerkleTreeBuilder();
    }

    // ============================================================
    // TEST 1: Construction avec 1 log
    // ============================================================

    @Test
    @DisplayName("Construire un arbre avec 1 log (racine = feuille)")
    void testBuildTreeWithSingleLog() throws CryptoException {
        String hash1 = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";

        MerkleTreeNode root = builder.buildTree(Arrays.asList(hash1));

        // Vérifications
        assertNotNull(root, "La racine ne doit pas être null");
        assertTrue(root.isRoot(), "La racine doit être racine");
        assertTrue(root.isLeaf(), "Avec 1 log, racine = feuille");
        assertEquals(hash1, root.getHash(), "Hash doit correspondre");
        assertEquals(0, root.getLevel(), "Niveau doit être 0");
    }

    // ============================================================
    // TEST 2: Construction avec 2 logs (arbre binaire parfait)
    // ============================================================

    @Test
    @DisplayName("Construire un arbre avec 2 logs (cas parfait)")
    void testBuildTreeWithTwoLogs() throws CryptoException {
        String hash1 = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        String hash2 = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";

        MerkleTreeNode root = builder.buildTree(Arrays.asList(hash1, hash2));

        // Vérifications
        assertNotNull(root, "La racine ne doit pas être null");
        assertTrue(root.isRoot(), "La racine doit être racine");
        assertFalse(root.isLeaf(), "Avec 2 logs, racine ≠ feuille");

        // Enfants
        assertNotNull(root.getLeft(), "Enfant gauche doit exister");
        assertNotNull(root.getRight(), "Enfant droit doit exister");

        // Enfants sont des feuilles
        assertTrue(root.getLeft().isLeaf(), "Enfant gauche doit être feuille");
        assertTrue(root.getRight().isLeaf(), "Enfant droit doit être feuille");

        // Hashes des enfants
        assertEquals(hash1, root.getLeft().getHash());
        assertEquals(hash2, root.getRight().getHash());

        // Niveau
        assertEquals(1, root.getLevel(), "Racine doit être au niveau 1");
        assertEquals(0, root.getLeft().getLevel(), "Feuilles au niveau 0");
    }

    // ============================================================
    // TEST 3: Construction avec 3 logs (cas impair)
    // ============================================================

    @Test
    @DisplayName("Construire un arbre avec 3 logs (nombre impair)")
    void testBuildTreeWithThreeLogs() throws CryptoException {
        String hash1 = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        String hash2 = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";
        String hash3 = "cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc";

        MerkleTreeNode root = builder.buildTree(Arrays.asList(hash1, hash2, hash3));

        assertNotNull(root, "La racine ne doit pas être null");
        assertTrue(root.isRoot(), "La racine doit être racine");

        // L'arbre doit avoir 3 feuilles
        List<MerkleTreeNode> leaves = builder.getLeaves(root);
        assertEquals(3, leaves.size(), "Doit y avoir 3 feuilles");
    }

    // ============================================================
    // TEST 4: Construction avec 4 logs (arbre binaire complet)
    // ============================================================

    @Test
    @DisplayName("Construire un arbre avec 4 logs (cas complet)")
    void testBuildTreeWithFourLogs() throws CryptoException {
        List<String> hashes = Arrays.asList(
                "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
                "cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc",
                "dddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddd"
        );

        MerkleTreeNode root = builder.buildTree(hashes);

        // Vérifications
        assertNotNull(root);
        assertTrue(root.isRoot());

        // Feuilles
        List<MerkleTreeNode> leaves = builder.getLeaves(root);
        assertEquals(4, leaves.size(), "Doit y avoir 4 feuilles");

        // Tous les hashes des feuilles doivent correspondre
        for (int i = 0; i < 4; i++) {
            assertEquals(hashes.get(i), leaves.get(i).getHash());
        }

        // Hauteur: 4 feuilles → 2 parents → 1 racine → hauteur = 2
        assertEquals(2, root.getLevel(), "Hauteur doit être 2");
    }

    // ============================================================
    // TEST 5: Les hashes des parents sont déterministes
    // ============================================================

    @Test
    @DisplayName("Les hashes des parents sont déterministes")
    void testParentHashesDeterministic() throws CryptoException {
        String hash1 = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
        String hash2 = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";

        // Construire l'arbre 2 fois
        MerkleTreeNode root1 = builder.buildTree(Arrays.asList(hash1, hash2));
        MerkleTreeNode root2 = builder.buildTree(Arrays.asList(hash1, hash2));

        // Les racines doivent avoir le même hash
        assertEquals(root1.getHash(), root2.getHash(),
                "Root hash doit être identique à chaque construction");
    }

    // ============================================================
    // TEST 6: Erreur si liste vide
    // ============================================================

    @Test
    @DisplayName("Erreur si liste de hashes vide")
    void testEmptyListThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> {
            builder.buildTree(new ArrayList<>());
        }, "Doit lever une exception pour liste vide");
    }

    // ============================================================
    // TEST 7: Construction avec 8 logs (puissance de 2)
    // ============================================================

    @Test
    @DisplayName("Construire un arbre avec 8 logs (2^3)")
    void testBuildTreeWithEightLogs() throws CryptoException {
        List<String> hashes = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            hashes.add(String.format("%064d", i)); // 64 chiffres
        }

        MerkleTreeNode root = builder.buildTree(hashes);

        List<MerkleTreeNode> leaves = builder.getLeaves(root);
        assertEquals(8, leaves.size(), "Doit y avoir 8 feuilles");

        // Hauteur: 8 → 4 → 2 → 1 = 3 niveaux
        assertEquals(3, root.getLevel(), "Hauteur doit être 3");
    }

    // ============================================================
    // TEST 8: Les parents ne sont pas null après construction
    // ============================================================

    @Test
    @DisplayName("Chaque feuille a un parent non-null")
    void testLeavesHaveParent() throws CryptoException {
        List<String> hashes = Arrays.asList(
                "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
                "cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc"
        );

        MerkleTreeNode root = builder.buildTree(hashes);
        List<MerkleTreeNode> leaves = builder.getLeaves(root);

        // Chaque feuille sauf la racine doit avoir un parent
        for (MerkleTreeNode leaf : leaves) {
            if (!leaf.isRoot()) {
                assertNotNull(leaf.getParent(), "Feuille doit avoir un parent");
            }
        }
    }
}
