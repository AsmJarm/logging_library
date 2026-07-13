package com.optimgov.logging.merkle;

import com.optimgov.logging.crypto.CryptoException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class MerkleTreeBuilderTest {

    private final MerkleTreeBuilder builder = new MerkleTreeBuilder();

    @Test
    void buildTree_listeNulle_lanceIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> builder.buildTree(null));
    }

    @Test
    void buildTree_listeVide_lanceIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> builder.buildTree(List.of()));
    }

    @Test
    void buildTree_uneSeuleFeuille_racineEstLaFeuilleElleMeme() throws CryptoException {
        MerkleTreeNode root = builder.buildTree(List.of("hashUnique1234567890"));

        assertEquals("hashUnique1234567890", root.getHash());
        assertTrue(root.isLeaf());
        assertEquals(0, root.getLevel());
    }

    @Test
    void buildTree_nombrePairDeFeuilles_construitUnArbreComplet() throws CryptoException {
        MerkleTreeNode root = builder.buildTree(List.of("hash00000001", "hash00000002", "hash00000003", "hash00000004"));

        assertFalse(root.isLeaf());
        assertEquals(2, root.getLevel());
        assertEquals(4, builder.getLeaves(root).size());
    }

    @Test
    void buildTree_nombreImpairDeFeuilles_dernierNoeudMonteDirectement() throws CryptoException {
        MerkleTreeNode root = builder.buildTree(List.of("hash00000001", "hash00000002", "hash00000003"));

        assertFalse(root.isLeaf());
        assertEquals(3, builder.getLeaves(root).size());
    }

    @Test
    void buildTree_cinqFeuilles_gereDeuxNiveauxImpairs() throws CryptoException {
        // 5 -> 3 (2 combinés + 1 monte) -> 2 (1 combiné + 1 monte) -> 1 racine
        MerkleTreeNode root = builder.buildTree(List.of("hash00000001", "hash00000002", "hash00000003", "hash00000004", "hash00000005"));

        assertEquals(5, builder.getLeaves(root).size());
        assertNotNull(root.getHash());
    }

    @Test
    void getLeaves_conserveLOrdreDOrigine() throws CryptoException {
        List<String> hashes = List.of("a1111111", "b2222222", "c3333333", "d4444444", "e5555555");
        MerkleTreeNode root = builder.buildTree(hashes);

        List<String> leafHashes = builder.getLeaves(root).stream()
                .map(MerkleTreeNode::getHash)
                .collect(Collectors.toList());

        assertEquals(hashes, leafHashes);
    }

    @Test
    void buildTree_memesHashesEnEntree_produitLeMemeRootHash() throws CryptoException {
        List<String> hashes = List.of("hash00000001", "hash00000002", "hash00000003", "hash00000004");

        MerkleTreeNode root1 = builder.buildTree(hashes);
        MerkleTreeNode root2 = new MerkleTreeBuilder().buildTree(hashes);

        assertEquals(root1.getHash(), root2.getHash());
    }
}
