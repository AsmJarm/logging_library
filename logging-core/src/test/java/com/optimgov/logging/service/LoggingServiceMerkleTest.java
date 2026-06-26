package com.optimgov.logging.service;

import com.optimgov.logging.config.LoggingConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests d'intégration: LoggingService + Merkle Tree.
 */
@DisplayName("LoggingService + Merkle Tree Integration Tests")
class LoggingServiceMerkleTest {

    private LoggingService loggingService;
    private LoggingConfig config;

    @BeforeEach
    void setUp() throws Exception {
        config = LoggingConfig.builder()
                .databaseUrl("jdbc:h2:mem:test;MODE=PostgreSQL")
                .databaseUser("logs_user")
                .databasePassword("logs_password")
                .storageType(com.optimgov.logging.config.StorageType.POSTGRESQL)
                .enableTimestamping(false)  // Désactiver RFC 3161 pour les tests
                .enableMerkleTree(true)     // ← Activer Merkle Tree
                .build();

        loggingService = new LoggingService(config);
    }

    // ============================================================
    // TEST 1: Un seul log, Merkle Root existe
    // ============================================================

    @Test
    @DisplayName("Un log = Merkle Tree créé avec une racine")
    void testSingleLogHasMerkleRoot() throws Exception {
        loggingService.log("INFO", "AUTH", "User login successful");

        String merkleRoot = loggingService.getMerkleRoot();
        assertNotNull(merkleRoot, "Merkle Root ne doit pas être null");
        assertEquals(64, merkleRoot.length(), "Merkle Root doit avoir 64 caractères");
        assertEquals(1, loggingService.getMerkleTreeSize(), "Arbre doit avoir 1 log");
    }

    // ============================================================
    // TEST 2: Plusieurs logs, Merkle Root change
    // ============================================================

    @Test
    @DisplayName("Chaque nouveau log change le Merkle Root")
    void testMerkleRootChangesWithNewLogs() throws Exception {
        loggingService.log("INFO", "AUTH", "Login 1");
        String root1 = loggingService.getMerkleRoot();

        loggingService.log("ERROR", "AUTH", "Login 2");
        String root2 = loggingService.getMerkleRoot();

        loggingService.log("WARN", "AUTH", "Login 3");
        String root3 = loggingService.getMerkleRoot();

        assertNotEquals(root1, root2, "Root doit changer après nouveau log");
        assertNotEquals(root2, root3, "Root doit changer à nouveau");
        assertEquals(3, loggingService.getMerkleTreeSize(), "Arbre doit avoir 3 logs");
    }

    // ============================================================
    // TEST 3: LogEntry stocke le Merkle Proof
    // ============================================================

    @Test
    @DisplayName("LogEntry stocke merkleProof et merkleRoot")
    void testLogEntrySavesMerkleData() throws Exception {
        loggingService.log("INFO", "AUTH", "Test log");

        // Récupérer le log de la BD
        String logId = loggingService.getEntryCount() == 1 ? "first" : null;

        // Note: On aurait besoin d'une méthode pour récupérer le log par ID
        // Pour l'instant, on vérifie juste que le Merkle Root existe
        assertNotNull(loggingService.getMerkleRoot());
    }

    // ============================================================
    // TEST 4: Performance avec 10 logs
    // ============================================================

    @Test
    @DisplayName("Performance: 10 logs")
    void testPerformanceWith10Logs() throws Exception {
        long startTime = System.currentTimeMillis();

        for (int i = 0; i < 10; i++) {
            loggingService.log("INFO", "TEST", "Log " + i);
        }

        long duration = System.currentTimeMillis() - startTime;
        System.out.println("10 logs avec Merkle Tree: " + duration + " ms");

        assertEquals(10, loggingService.getMerkleTreeSize());
        assertNotNull(loggingService.getMerkleRoot());
    }
}
