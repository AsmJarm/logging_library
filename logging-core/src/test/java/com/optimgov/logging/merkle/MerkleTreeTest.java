package com.optimgov.logging.merkle;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MerkleTreeTest {

    @Test
    void getRootHash_avantBuild_retourneNull() {
        MerkleTree tree = new MerkleTree();

        assertNull(tree.getRootHash());
    }

    @Test
    void build_puisGetRootHash_retourneLeHashDeLaRacine() throws Exception {
        MerkleTree tree = new MerkleTree();

        tree.build(List.of("hash00000001", "hash00000002", "hash00000003", "hash00000004"));

        assertNotNull(tree.getRootHash());
    }

    @Test
    void generateProof_indexHorsBornes_lanceIllegalArgumentException() throws Exception {
        MerkleTree tree = new MerkleTree();
        tree.build(List.of("hash00000001", "hash00000002"));

        assertThrows(IllegalArgumentException.class, () -> tree.generateProof(5));
    }

    @Test
    void generateProof_etVerify_valablePourChaqueFeuille() throws Exception {
        // 5 feuilles pour couvrir à la fois les branches LEFT et RIGHT
        // du calcul de position dans generateProof(), et les deux branches
        // de combinaison (LEFT/RIGHT) dans MerkleProof.verify().
        List<String> hashes = List.of("hash00000001", "hash00000002", "hash00000003", "hash00000004", "hash00000005");
        MerkleTree tree = new MerkleTree();
        tree.build(hashes);

        for (int i = 0; i < hashes.size(); i++) {
            MerkleProof proof = tree.generateProof(i);
            assertTrue(proof.verify(hashes.get(i)),
                    "La preuve doit être valide pour l'index " + i);
        }
    }

    @Test
    void generateProof_hashAltere_produitUnePreuveInvalide() throws Exception {
        MerkleTree tree = new MerkleTree();
        tree.build(List.of("hash00000001", "hash00000002", "hash00000003", "hash00000004"));

        MerkleProof proof = tree.generateProof(0);

        assertFalse(proof.verify("hashAltereParUnAttaquant"));
    }

    @Test
    void generateProof_contientLeBonNombreDEtapes() throws Exception {
        // Pour 4 feuilles, l'arbre a 2 niveaux -> chemin de 2 nœuds
        MerkleTree tree = new MerkleTree();
        tree.build(List.of("hash00000001", "hash00000002", "hash00000003", "hash00000004"));

        MerkleProof proof = tree.generateProof(0);

        assertEquals(2, proof.getPath().size());
    }
}
