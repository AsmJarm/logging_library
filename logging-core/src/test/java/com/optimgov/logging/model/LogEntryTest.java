package com.optimgov.logging.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LogEntryTest {

    private LogEntry buildEntry(String id, long timestamp) {
        return LogEntry.builder()
                .id(id)
                .timestamp(timestamp)
                .level("INFO")
                .source("com.example.auth")
                .message("User logged in")
                .previousHash(null)
                .build();
    }

    // ================= Builder =================

    @Test
    void builder_renseigneToutesLesProprietes() {
        LogEntry entry = LogEntry.builder()
                .id("id-1")
                .timestamp(1000L)
                .rfc3161Timestamp("2025-03-31T12:34:56Z")
                .timestampToken("token-abc")
                .level("INFO")
                .source("com.example.auth")
                .message("User logged in")
                .previousHash("prevHash1234")
                .contentHash("contentHash1234")
                .merkleRoot("merkleRoot1234")
                .merkleProof("{\"logIndex\":0}")
                .build();

        assertEquals("id-1", entry.getId());
        assertEquals(1000L, entry.getTimestamp());
        assertEquals("2025-03-31T12:34:56Z", entry.getRfc3161Timestamp());
        assertEquals("token-abc", entry.getTimestampToken());
        assertEquals("INFO", entry.getLevel());
        assertEquals("com.example.auth", entry.getSource());
        assertEquals("User logged in", entry.getMessage());
        assertEquals("prevHash1234", entry.getPreviousHash());
        assertEquals("contentHash1234", entry.getContentHash());
        assertEquals("merkleRoot1234", entry.getMerkleRoot());
        assertEquals("{\"logIndex\":0}", entry.getMerkleProof());
    }

    // ================= toHashableString() =================

    @Test
    void toHashableString_estDeterministe() {
        LogEntry entry1 = buildEntry("id-1", 1000L);
        LogEntry entry2 = buildEntry("id-1", 1000L);

        assertEquals(entry1.toHashableString(), entry2.toHashableString());
    }

    @Test
    void toHashableString_changeSiUnChampChange() {
        LogEntry entry1 = buildEntry("id-1", 1000L);
        LogEntry entry2 = buildEntry("id-2", 1000L);

        assertNotEquals(entry1.toHashableString(), entry2.toHashableString());
    }

    @Test
    void toHashableString_gerePreviousHashNull() {
        LogEntry entry = buildEntry("id-1", 1000L);

        assertDoesNotThrow(entry::toHashableString);
        assertTrue(entry.toHashableString().contains("null"));
    }

    @Test
    void toHashableString_ignoreLesChampsMerkle() {
        // toHashableString ne doit pas dépendre de merkleRoot/merkleProof
        // (calculés après le hash de contenu)
        LogEntry entry1 = buildEntry("id-1", 1000L);
        LogEntry entry2 = buildEntry("id-1", 1000L);
        entry2.setMerkleRoot("unRootDifferent");
        entry2.setMerkleProof("uneProofDifferente");

        assertEquals(entry1.toHashableString(), entry2.toHashableString());
    }

    // ================= toMerkleString() =================

    @Test
    void toMerkleString_utiliseNullLitteralSiMerkleProofAbsente() {
        LogEntry entry = buildEntry("id-1", 1000L);
        entry.setContentHash("hashDuContenu");

        assertEquals("id-1|hashDuContenu|null", entry.toMerkleString());
    }

    @Test
    void toMerkleString_incluLaProofSiPresente() {
        LogEntry entry = buildEntry("id-1", 1000L);
        entry.setContentHash("hashDuContenu");
        entry.setMerkleProof("{\"logIndex\":2}");

        assertEquals("id-1|hashDuContenu|{\"logIndex\":2}", entry.toMerkleString());
    }

    // ================= toString() =================

    @Test
    void toString_avecChampsNuls_neLevePasException() {
        LogEntry entry = buildEntry("id-1", 1000L);
        // contentHash, merkleRoot, previousHash restent tous null

        assertDoesNotThrow(entry::toString);
        String result = entry.toString();
        assertTrue(result.contains("pending"));
        assertTrue(result.contains("none"));
        assertTrue(result.contains("first"));
    }

    @Test
    void toString_avecHashCourt_neLevePasException() {
        // Cas qui faisait planter l'ancienne version : hash de moins de 8 caractères
        LogEntry entry = buildEntry("id-1", 1000L);
        entry.setContentHash("a");
        entry.setMerkleRoot("bb");
        entry.setPreviousHash("c");

        assertDoesNotThrow(entry::toString);
        String result = entry.toString();
        assertTrue(result.contains("a..."));
        assertTrue(result.contains("bb..."));
        assertTrue(result.contains("c..."));
    }

    @Test
    void toString_avecHashLong_tronqueA8Caracteres() {
        LogEntry entry = buildEntry("id-1", 1000L);
        entry.setContentHash("0123456789abcdef");
        entry.setMerkleRoot("fedcba9876543210");
        entry.setPreviousHash("aaaaaaaabbbbbbbb");

        String result = entry.toString();

        assertTrue(result.contains("01234567..."));
        assertTrue(result.contains("fedcba98..."));
        assertTrue(result.contains("aaaaaaaa..."));
    }

    @Test
    void toString_utiliseRfc3161TimestampSiPresent() {
        LogEntry entry = buildEntry("id-1", 1000L);
        entry.setRfc3161Timestamp("2025-03-31T12:34:56Z");

        String result = entry.toString();

        assertTrue(result.contains("2025-03-31T12:34:56Z"));
    }

    @Test
    void toString_utiliseTimestampLocalSiRfc3161Absent() {
        LogEntry entry = buildEntry("id-1", 1000L);

        String result = entry.toString();

        assertTrue(result.contains("1000"));
    }

    // ================= equals() / hashCode() (générés par Lombok @Data) =================

    @Test
    void equals_deuxEntreesAvecMemesChamps_sontEgales() {
        LogEntry entry1 = buildEntry("id-1", 1000L);
        LogEntry entry2 = buildEntry("id-1", 1000L);

        assertEquals(entry1, entry2);
        assertEquals(entry1.hashCode(), entry2.hashCode());
    }

    @Test
    void equals_deuxEntreesAvecIdDifferent_neSontPasEgales() {
        LogEntry entry1 = buildEntry("id-1", 1000L);
        LogEntry entry2 = buildEntry("id-2", 1000L);

        assertNotEquals(entry1, entry2);
    }

    @Test
    void equals_uneEntreeEtNull_neSontPasEgales() {
        LogEntry entry = buildEntry("id-1", 1000L);

        assertNotEquals(null, entry);
    }

    // ================= Getters/Setters divers =================

    @Test
    void settersEtGetters_fonctionnentPourTousLesChamps() {
        LogEntry entry = new LogEntry();

        entry.setId("id-2");
        entry.setTimestamp(2000L);
        entry.setRfc3161Timestamp("ts");
        entry.setTimestampToken("token");
        entry.setLevel("ERROR");
        entry.setSource("src");
        entry.setMessage("msg");
        entry.setPreviousHash("prev");
        entry.setContentHash("content");
        entry.setMerkleRoot("root");
        entry.setMerkleProof("proof");

        assertEquals("id-2", entry.getId());
        assertEquals(2000L, entry.getTimestamp());
        assertEquals("ts", entry.getRfc3161Timestamp());
        assertEquals("token", entry.getTimestampToken());
        assertEquals("ERROR", entry.getLevel());
        assertEquals("src", entry.getSource());
        assertEquals("msg", entry.getMessage());
        assertEquals("prev", entry.getPreviousHash());
        assertEquals("content", entry.getContentHash());
        assertEquals("root", entry.getMerkleRoot());
        assertEquals("proof", entry.getMerkleProof());
    }

    @Test
    void constructeurSansArgument_creeUneEntreeVide() {
        LogEntry entry = new LogEntry();

        assertNull(entry.getId());
        assertEquals(0L, entry.getTimestamp());
    }

    @Test
    void constructeurAvecTousLesArguments_fonctionne() {
        LogEntry entry = new LogEntry(
                "id-3", 3000L, "ts", "token", "WARN", "src", "msg",
                "prev", "content", "root", "proof"
        );

        assertEquals("id-3", entry.getId());
        assertEquals("WARN", entry.getLevel());
    }
}
