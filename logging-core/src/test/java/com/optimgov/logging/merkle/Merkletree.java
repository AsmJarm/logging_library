package com.optimgov.logging.merkle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Couvre le code généré par Lombok (@Data, @Builder) sur MerkleTreeNode.
 *
 * ATTENTION : ces tests utilisent volontairement des nœuds STANDALONE
 * (créés via le builder, sans passer par internal() qui relie left/right/parent).
 * Une fois qu'un nœud a un parent et des enfants qui se référencent
 * mutuellement, appeler equals()/hashCode() dessus (générés par @Data,
 * qui parcourent TOUS les champs y compris parent/left/right) provoque
 * une récursion infinie -> StackOverflowError. Voir l'explication détaillée
 * envoyée séparément.
 */
class MerkleTreeNodeBoilerplateTest {

    // ================= Getters/Setters =================

    @Test
    void gettersEtSetters_fonctionnent() {
        MerkleTreeNode node = new MerkleTreeNode();

        node.setHash("hash1234");
        node.setIndex(2);
        node.setLevel(1);

        assertEquals("hash1234", node.getHash());
        assertEquals(2, node.getIndex());
        assertEquals(1, node.getLevel());
        assertNull(node.getLeft());
        assertNull(node.getRight());
        assertNull(node.getParent());
    }

    @Test
    void constructeurAllArgs_fonctionne() {
        MerkleTreeNode node = new MerkleTreeNode("hash1234", 0, null, null, null, 0);

        assertEquals("hash1234", node.getHash());
        assertEquals(0, node.getIndex());
    }

    // ================= equals / hashCode (nœuds standalone uniquement) =================

    @Test
    void equals_deuxNoeudsStandaloneAvecMemesChamps_sontEgaux() {
        MerkleTreeNode node1 = MerkleTreeNode.builder().hash("h").index(0).level(0).build();
        MerkleTreeNode node2 = MerkleTreeNode.builder().hash("h").index(0).level(0).build();

        assertEquals(node1, node2);
        assertEquals(node1.hashCode(), node2.hashCode());
    }

    @Test
    void equals_deuxNoeudsStandaloneAvecHashDifferent_neSontPasEgaux() {
        MerkleTreeNode node1 = MerkleTreeNode.builder().hash("h1").index(0).level(0).build();
        MerkleTreeNode node2 = MerkleTreeNode.builder().hash("h2").index(0).level(0).build();

        assertNotEquals(node1, node2);
    }

    @Test
    void equals_avecNull_retourneFalse() {
        MerkleTreeNode node = MerkleTreeNode.builder().hash("h").build();

        assertNotEquals(null, node);
    }

    @Test
    void equals_memeInstance_retourneTrue() {
        // Sûr même sur un nœud connecté : comparaison par référence, pas de récursion
        MerkleTreeNode left = MerkleTreeNode.leaf("gauche12", 0);
        MerkleTreeNode right = MerkleTreeNode.leaf("droite12", 1);
        MerkleTreeNode parent = MerkleTreeNode.internal(left, right, "parent12", 1);

        assertEquals(parent, parent);
        assertEquals(left, left);
    }

    // ================= toString (sûr même sur nœuds connectés : override manuel) =================

    @Test
    void toString_surNoeudStandalone_neLevePasException() {
        MerkleTreeNode node = MerkleTreeNode.builder().hash("hash1234").level(0).build();

        assertDoesNotThrow(node::toString);
    }

    @Test
    void toString_surNoeudConnecte_neLevePasException() {
        // toString() est surchargé manuellement (pas Lombok) donc pas de risque
        // de récursion même sur un nœud avec parent/enfants
        MerkleTreeNode left = MerkleTreeNode.leaf("gauche12", 0);
        MerkleTreeNode right = MerkleTreeNode.leaf("droite12", 1);
        MerkleTreeNode parent = MerkleTreeNode.internal(left, right, "parent12", 1);

        assertDoesNotThrow(parent::toString);
        assertDoesNotThrow(left::toString);
    }

    @Test
    void builder_toString_neLevePasException() {
        MerkleTreeNode.MerkleTreeNodeBuilder builder = MerkleTreeNode.builder().hash("h");

        assertDoesNotThrow(builder::toString);
    }
}