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
 * Tests pour MerkleTree (Facade).
 *
 * Teste l'interface générale du Merkle Tree.
 */
@DisplayName("Merkle Tree Facade Tests")
class MerkleTreeTest {

    private MerkleTree merkleTree;

    @BeforeEach
    void setUp() {
        merkleTree = new MerkleTree();
    }

    // ============================================================
    // TEST 1: Construire et obtenir le root hash
    // ============================================================

    @Test
    @DisplayName("Construire l'arbre et obtenir le root hash")
    void testBuildAndGetRootHash() throws CryptoException {
        List<String> hashes = Arrays.asList(
                "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
        );

        merkleTree.build(hashes);

        String rootHash = merkleTree.getRootHash();
        assertNotNull(rootHash, "Root hash ne doit pas être null");
        assertEquals(64, rootHash.length(), "Root hash doit avoir 64 caractères");
    }

    // ============================================================
    // TEST 2: Générer et vérifier une preuve
    // ============================================================

    @Test
    @DisplayName("Générer une preuve et la vérifier")
    void testGenerateAndVerifyProof() throws CryptoException {
        List<String> hashes = Arrays.asList(
                "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
                "cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc",
                "dddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddd"
        );

        merkleTree.build(hashes);

        // Générer preuve pour log #2
        MerkleProof proof = merkleTree.generateProof(2);

        assertNotNull(proof, "Preuve ne doit pas être null");
        assertEquals(2, proof.getLogIndex(), "Index doit être 2");
        assertEquals(hashes.get(2), proof.getLogHash(), "Hash doit correspondre");

        // Vérifier
        assertTrue(proof.verify(hashes.get(2)), "Preuve doit être valide");
    }

    // ============================================================
    // TEST 3: Erreur si index hors limites
    // ============================================================

    @Test
    @DisplayName("Erreur si index de log hors limites")
    void testGenerateProofOutOfBounds() throws CryptoException {
        List<String> hashes = Arrays.asList(
                "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
        );

        merkleTree.build(hashes);

        assertThrows(IllegalArgumentException.class, () -> {
            merkleTree.generateProof(10); // Index invalide
        }, "Doit lever une exception pour index hors limites");
    }

    // ============================================================
    // TEST 4: Root hash immuable entre les appels
    // ============================================================

    @Test
    @DisplayName("Root hash immuable entre les appels")
    void testRootHashImmutable() throws CryptoException {
        List<String> hashes = Arrays.asList(
                "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
        );

        merkleTree.build(hashes);

        String root1 = merkleTree.getRootHash();
        String root2 = merkleTree.getRootHash();

        assertEquals(root1, root2, "Root hash doit rester constant");
    }

    // ============================================================
    // TEST 5: Cas d'usage réaliste: 100 logs
    // ============================================================

    @Test
    @DisplayName("Performance: 100 logs")
    void testPerformanceWith100Logs() throws CryptoException {
        List<String> hashes = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            hashes.add(String.format("%064d", i));
        }

        long startTime = System.currentTimeMillis();
        merkleTree.build(hashes);
        long buildTime = System.currentTimeMillis() - startTime;

        System.out.println("Construction de 100 logs: " + buildTime + " ms");

        // Root hash doit exister
        assertNotNull(merkleTree.getRootHash());

        // Preuve pour log #50
        startTime = System.currentTimeMillis();
        MerkleProof proof = merkleTree.generateProof(50);
        long proofTime = System.currentTimeMillis() - startTime;

        System.out.println("Génération preuve pour log #50: " + proofTime + " ms");

        // Vérification
        assertTrue(proof.verify(hashes.get(50)));
    }

    // ============================================================
    // TEST 6: Modification de log = root hash change
    // ============================================================

    @Test
    @DisplayName("Modification d'un log = root hash change")
    void testRootHashChangesWhenLogModified() throws CryptoException {
        List<String> hashes1 = Arrays.asList(
                "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
        );

        merkleTree.build(hashes1);
        String root1 = merkleTree.getRootHash();

        // Modifier le hash du second log
        List<String> hashes2 = Arrays.asList(
                "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                "cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc"  // Différent!
        );

        MerkleTree merkleTree2 = new MerkleTree();
        merkleTree2.build(hashes2);
        String root2 = merkleTree2.getRootHash();

        assertNotEquals(root1, root2,
                "Root hash doit changer si un log est modifié");
    }
}
