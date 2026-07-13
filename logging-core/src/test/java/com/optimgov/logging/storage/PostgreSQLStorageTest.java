package com.optimgov.logging.storage;

import com.optimgov.logging.model.LogEntry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires pour PostgreSQLStorage.
 *
 * Utilise H2 Database (in-memory) pour tester sans PostgreSQL réel.
 * H2 est compatible SQL avec PostgreSQL pour ces tests.
 */
class PostgreSQLStorageTest {

    private PostgreSQLStorage storage;
    private static final String H2_URL = "jdbc:h2:mem:test;MODE=PostgreSQL";
    private static final String H2_USER = "logs_user";
    private static final String H2_PASS = "password";

    @BeforeEach
    void setUp() throws Exception {
        // Créer storage avec H2 (simulation PostgreSQL)
        storage = new PostgreSQLStorage(H2_URL, H2_USER, H2_PASS);
        storage.initializeSchema();
    }



    @AfterEach
    void tearDown() {
        if (storage != null) {
            storage.close();
        }
    }

    @Test
    void testSaveAndFindById() throws Exception {
        // Créer une entrée
        LogEntry entry = LogEntry.builder()
                .id(UUID.randomUUID().toString())
                .timestamp(System.nanoTime())
                .level("INFO")
                .source("com.example.test")
                .message("Test message")
                .contentHash("a7f3e2d1c9b4f8e2a1b3c5d7e9f0a1b2c3d4e5f6")
                .previousHash(null)
                .build();

        // Sauvegarder
        storage.save(entry);

        // Récupérer
        Optional<LogEntry> retrieved = storage.findById(entry.getId());

        assertTrue(retrieved.isPresent(), "Entry should be found");
        assertEquals(entry.getId(), retrieved.get().getId());
        assertEquals(entry.getMessage(), retrieved.get().getMessage());
        assertEquals(entry.getContentHash(), retrieved.get().getContentHash());
    }

    @Test
    void testSaveMultipleAndFindAll() throws Exception {
        // Créer 3 entrées
        LogEntry entry1 = LogEntry.builder()
                .id(UUID.randomUUID().toString())
                .timestamp(System.nanoTime())
                .level("INFO")
                .source("com.example")
                .message("Message 1")
                .contentHash("hash1")
                .previousHash(null)
                .build();

        LogEntry entry2 = LogEntry.builder()
                .id(UUID.randomUUID().toString())
                .timestamp(System.nanoTime() + 1000)
                .level("WARN")
                .source("com.example")
                .message("Message 2")
                .contentHash("hash2")
                .previousHash("hash1")
                .build();

        LogEntry entry3 = LogEntry.builder()
                .id(UUID.randomUUID().toString())
                .timestamp(System.nanoTime() + 2000)
                .level("ERROR")
                .source("com.example")
                .message("Message 3")
                .contentHash("hash3")
                .previousHash("hash2")
                .build();

        // Sauvegarder tous
        storage.save(entry1);
        storage.save(entry2);
        storage.save(entry3);

        // Récupérer tous
        List<LogEntry> all = storage.findAll();

        assertEquals(3, all.size());
        assertEquals("Message 1", all.get(0).getMessage());
        assertEquals("Message 2", all.get(1).getMessage());
        assertEquals("Message 3", all.get(2).getMessage());
    }

    @Test
    void testFindBySource() throws Exception {
        LogEntry entry1 = LogEntry.builder()
                .id(UUID.randomUUID().toString())
                .timestamp(System.nanoTime())
                .level("INFO")
                .source("com.example.auth")
                .message("Login")
                .contentHash("hash1")
                .build();

        LogEntry entry2 = LogEntry.builder()
                .id(UUID.randomUUID().toString())
                .timestamp(System.nanoTime() + 1000)
                .level("INFO")
                .source("com.example.payment")
                .message("Payment")
                .contentHash("hash2")
                .build();

        LogEntry entry3 = LogEntry.builder()
                .id(UUID.randomUUID().toString())
                .timestamp(System.nanoTime() + 2000)
                .level("INFO")
                .source("com.example.auth")
                .message("Logout")
                .contentHash("hash3")
                .build();

        storage.save(entry1);
        storage.save(entry2);
        storage.save(entry3);

        // Récupérer par source
        List<LogEntry> authLogs = storage.findBySource("com.example.auth");

        assertEquals(2, authLogs.size());
        assertTrue(authLogs.stream().allMatch(e -> "com.example.auth".equals(e.getSource())));
    }

    @Test
    void testCount() throws Exception {
        // Compter (vide)
        long initialCount = storage.count();
        assertEquals(0, initialCount);

        // Ajouter 3
        for (int i = 0; i < 3; i++) {
            LogEntry entry = LogEntry.builder()
                    .id(UUID.randomUUID().toString())
                    .timestamp(System.nanoTime() + i)
                    .level("INFO")
                    .source("com.example")
                    .message("Message " + i)
                    .contentHash("hash" + i)
                    .build();
            storage.save(entry);
        }

        // Compter (3)
        long finalCount = storage.count();
        assertEquals(3, finalCount);
    }

    @Test
    void testChaining() throws Exception {
        // Créer chaîne: entry1 → entry2 → entry3
        LogEntry entry1 = LogEntry.builder()
                .id("entry-1")
                .timestamp(1000L)
                .level("INFO")
                .source("app")
                .message("First")
                .contentHash("hash1")
                .previousHash(null)
                .build();

        LogEntry entry2 = LogEntry.builder()
                .id("entry-2")
                .timestamp(2000L)
                .level("INFO")
                .source("app")
                .message("Second")
                .contentHash("hash2")
                .previousHash("hash1")  // ← Chaîné à entry1
                .build();

        LogEntry entry3 = LogEntry.builder()
                .id("entry-3")
                .timestamp(3000L)
                .level("INFO")
                .source("app")
                .message("Third")
                .contentHash("hash3")
                .previousHash("hash2")  // ← Chaîné à entry2
                .build();

        storage.save(entry1);
        storage.save(entry2);
        storage.save(entry3);

        // Vérifier chaînage
        Optional<LogEntry> e1 = storage.findById("entry-1");
        Optional<LogEntry> e2 = storage.findById("entry-2");
        Optional<LogEntry> e3 = storage.findById("entry-3");

        assertTrue(e1.isPresent());
        assertTrue(e2.isPresent());
        assertTrue(e3.isPresent());

        assertEquals("hash1", e1.get().getContentHash());
        assertEquals("hash1", e2.get().getPreviousHash());
        assertEquals("hash2", e3.get().getPreviousHash());
    }

    @Test
    void testFindByIdNotFound() throws Exception {
        Optional<LogEntry> result = storage.findById("non-existent-id");
        assertFalse(result.isPresent());
    }

    @Test
    void testUniqueContentHash() throws Exception {
        LogEntry entry1 = LogEntry.builder()
                .id(UUID.randomUUID().toString())
                .timestamp(System.nanoTime())
                .level("INFO")
                .source("app")
                .message("Message")
                .contentHash("unique-hash")
                .build();

        LogEntry entry2 = LogEntry.builder()
                .id(UUID.randomUUID().toString())
                .timestamp(System.nanoTime() + 1000)
                .level("INFO")
                .source("app")
                .message("Different")
                .contentHash("unique-hash")  // ← Même hash!
                .build();

        storage.save(entry1);

        // Deuxième avec même hash devrait échouer
        assertThrows(Exception.class, () -> {
            storage.save(entry2);
        });
    }
}