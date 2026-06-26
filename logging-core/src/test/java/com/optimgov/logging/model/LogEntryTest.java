package com.optimgov.logging.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires pour LogEntry (avec RFC 3161 + Merkle tree).
 */
class LogEntryTest {

    @Test
    void testLogEntryCreationWithRFC3161() {
        LogEntry entry = LogEntry.builder()
                .id("550e8400-e29b-41d4-a716-446655440000")
                .timestamp(1711900800000000000L)
                .rfc3161Timestamp("2025-03-31T12:34:56.123Z")
                .timestampToken("MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA...")
                .level("INFO")
                .source("com.example.auth")
                .message("User logged in")
                .previousHash(null)
                .merkleRoot(null)
                .merkleProof(null)
                .build();

        assertEquals("550e8400-e29b-41d4-a716-446655440000", entry.getId());
        assertEquals("2025-03-31T12:34:56.123Z", entry.getRfc3161Timestamp());
        assertNotNull(entry.getTimestampToken());
    }

    @Test
    void testToHashableString() {
        LogEntry entry = LogEntry.builder()
                .id("log-001")
                .timestamp(1234567890L)
                .rfc3161Timestamp("2025-03-31T12:34:56Z")
                .level("INFO")
                .source("com.example")
                .message("Test message")
                .previousHash(null)
                .build();

        String hashable = entry.toHashableString();

        // Format: id|timestamp|level|source|message|previousHash|rfc3161Timestamp
        String expected = "log-001|1234567890|INFO|com.example|Test message|null|2025-03-31T12:34:56Z";
        assertEquals(expected, hashable);
    }

    @Test
    void testToHashableStringWithPreviousHash() {
        LogEntry entry = LogEntry.builder()
                .id("log-002")
                .timestamp(1234567891L)
                .rfc3161Timestamp("2025-03-31T12:34:57Z")
                .level("WARN")
                .source("com.example.payment")
                .message("Payment processed")
                .previousHash("a7f3e2d1c9b4f8e2")
                .build();

        String hashable = entry.toHashableString();

        String expected = "log-002|1234567891|WARN|com.example.payment|Payment processed|a7f3e2d1c9b4f8e2|2025-03-31T12:34:57Z";
        assertEquals(expected, hashable);
    }

    @Test
    void testToMerkleString() {
        LogEntry entry = LogEntry.builder()
                .id("log-merkle-001")
                .timestamp(1234567890L)
                .level("INFO")
                .source("com.example")
                .message("Merkle test")
                .contentHash("a1b2c3d4e5f6g7h8i9j0k1l2m3n4o5p6")
                .merkleProof("left->parent->root")
                .build();

        String merkle = entry.toMerkleString();

        // Format: id|contentHash|merkleProof
        String expected = "log-merkle-001|a1b2c3d4e5f6g7h8i9j0k1l2m3n4o5p6|left->parent->root";
        assertEquals(expected, merkle);
    }

    @Test
    void testToMerkleStringWithNullProof() {
        LogEntry entry = LogEntry.builder()
                .id("log-merkle-002")
                .timestamp(1234567891L)
                .level("INFO")
                .source("com.example")
                .message("Merkle test - no proof yet")
                .contentHash("f1e2d3c4b5a6e7d8c9f0a1b2c3d4e5f6")
                .merkleProof(null)  // Pas encore calculé
                .build();

        String merkle = entry.toMerkleString();

        assertTrue(merkle.contains("null"));
    }

    @Test
    void testChaining() {
        // Log 1: début de la chaîne
        LogEntry log1 = LogEntry.builder()
                .id("entry-1")
                .timestamp(1000L)
                .rfc3161Timestamp("2025-03-31T12:00:00Z")
                .level("INFO")
                .source("app")
                .message("First log")
                .previousHash(null)
                .contentHash("hash1")
                .merkleRoot("merkle-root-1")
                .build();

        // Log 2: chaîné à log1
        LogEntry log2 = LogEntry.builder()
                .id("entry-2")
                .timestamp(2000L)
                .rfc3161Timestamp("2025-03-31T12:00:01Z")
                .level("INFO")
                .source("app")
                .message("Second log")
                .previousHash("hash1")  // ← Référence log1
                .contentHash("hash2")
                .merkleRoot("merkle-root-2")
                .build();

        assertEquals("hash1", log1.getContentHash());
        assertEquals("hash1", log2.getPreviousHash());
        assertTrue(log2.toHashableString().contains("hash1"));
    }

    @Test
    void testMerkleTreeStructure() {
        // Simule une structure Merkle tree simple
        LogEntry leaf1 = LogEntry.builder()
                .id("leaf-1")
                .timestamp(1000L)
                .level("INFO")
                .source("app")
                .message("Message 1")
                .contentHash("leaf1-hash")
                .merkleProof("left")  // Position dans l'arbre
                .merkleRoot("root-hash-1")
                .build();

        LogEntry leaf2 = LogEntry.builder()
                .id("leaf-2")
                .timestamp(2000L)
                .level("INFO")
                .source("app")
                .message("Message 2")
                .contentHash("leaf2-hash")
                .merkleProof("right")  // Position dans l'arbre
                .merkleRoot("root-hash-1")  // Même racine
                .build();

        // Tous les logs d'un bloc partagent la même merkleRoot
        assertEquals("root-hash-1", leaf1.getMerkleRoot());
        assertEquals("root-hash-1", leaf2.getMerkleRoot());
    }

    @Test
    void testToHashableStringIsDeterministic() {
        LogEntry entry = LogEntry.builder()
                .id("log-003")
                .timestamp(1234567892L)
                .rfc3161Timestamp("2025-03-31T12:34:58Z")
                .level("ERROR")
                .source("com.example.security")
                .message("Suspicious activity")
                .previousHash("b9d4c5e8f1a2b3c4")
                .build();

        String hashable1 = entry.toHashableString();
        String hashable2 = entry.toHashableString();

        assertEquals(hashable1, hashable2, "toHashableString() doit être déterministe");
    }

    @Test
    void testRFC3161Integration() {
        LogEntry entry = LogEntry.builder()
                .id("log-rfc3161")
                .timestamp(System.nanoTime())
                .rfc3161Timestamp("2025-03-31T14:32:45.567Z")
                .timestampToken("TSA-TOKEN-12345")
                .level("CRITICAL")
                .source("com.example.security")
                .message("Critical security event")
                .contentHash("critical-hash")
                .build();

        assertNotNull(entry.getRfc3161Timestamp());
        assertNotNull(entry.getTimestampToken());
        assertTrue(entry.getRfc3161Timestamp().contains("2025"));
    }
}
