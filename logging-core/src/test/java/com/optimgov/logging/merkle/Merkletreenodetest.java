package com.optimgov.logging.merkle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MerkleTreeNodeTest {

    @Test
    void leaf_creeUneFeuilleAuNiveauZero() {
        MerkleTreeNode leaf = MerkleTreeNode.leaf("abc123def456", 5);

        assertEquals("abc123def456", leaf.getHash());
        assertEquals(5, leaf.getIndex());
        assertEquals(0, leaf.getLevel());
        assertTrue(leaf.isLeaf());
    }

    @Test
    void leaf_sansParent_estConsidereeCommeRacine() {
        MerkleTreeNode leaf = MerkleTreeNode.leaf("abc123def456", 0);

        assertTrue(leaf.isRoot());
        assertNull(leaf.getSibling());
    }

    @Test
    void internal_combineDeuxEnfantsEtFixeLeParent() {
        MerkleTreeNode left = MerkleTreeNode.leaf("hashGauche123", 0);
        MerkleTreeNode right = MerkleTreeNode.leaf("hashDroite123", 1);

        MerkleTreeNode parent = MerkleTreeNode.internal(left, right, "hashCombine123", 1);

        assertEquals("hashCombine123", parent.getHash());
        assertEquals(left, parent.getLeft());
        assertEquals(right, parent.getRight());
        assertEquals(1, parent.getLevel());
        assertFalse(parent.isLeaf());
        assertTrue(parent.isRoot());

        assertEquals(parent, left.getParent());
        assertEquals(parent, right.getParent());
    }

    @Test
    void getSibling_depuisEnfantGauche_retourneEnfantDroit() {
        MerkleTreeNode left = MerkleTreeNode.leaf("hashGauche123", 0);
        MerkleTreeNode right = MerkleTreeNode.leaf("hashDroite123", 1);
        MerkleTreeNode.internal(left, right, "hashCombine123", 1);

        assertEquals(right, left.getSibling());
    }

    @Test
    void getSibling_depuisEnfantDroit_retourneEnfantGauche() {
        MerkleTreeNode left = MerkleTreeNode.leaf("hashGauche123", 0);
        MerkleTreeNode right = MerkleTreeNode.leaf("hashDroite123", 1);
        MerkleTreeNode.internal(left, right, "hashCombine123", 1);

        assertEquals(left, right.getSibling());
    }

    @Test
    void isRoot_avecParent_retourneFalse() {
        MerkleTreeNode left = MerkleTreeNode.leaf("hashGauche123", 0);
        MerkleTreeNode right = MerkleTreeNode.leaf("hashDroite123", 1);
        MerkleTreeNode.internal(left, right, "hashCombine123", 1);

        assertFalse(left.isRoot());
        assertFalse(right.isRoot());
    }

    @Test
    void toString_contientHashTronqueEtEtat() {
        MerkleTreeNode leaf = MerkleTreeNode.leaf("0123456789abcdef", 0);

        String result = leaf.toString();

        assertTrue(result.contains("01234567..."));
        assertTrue(result.contains("isLeaf=true"));
        assertTrue(result.contains("isRoot=true"));
    }
}
