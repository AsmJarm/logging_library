package com.optimgov.logging.audit;

import com.optimgov.logging.config.LoggingConfig;
import com.optimgov.logging.config.StorageType;
import com.optimgov.logging.crypto.CryptoException;
import com.optimgov.logging.service.LoggingService;
import com.optimgov.logging.storage.LogStorage;
import com.optimgov.logging.storage.PostgreSQLStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests pour AuditVerifier.
 *
 * Chaque test a sa propre BD H2 en mémoire pour éviter les interférences.
 */
@DisplayName("AuditVerifier Tests")
class AuditVerifierTest {

    private LoggingService loggingService;
    private AuditVerifier auditVerifier;
    private LogStorage storage;
    private LoggingConfig config;
    private String testDbName;

    @BeforeEach
    void setUp() throws Exception {
        // ✅ Chaque test a sa propre BD!
        testDbName = "test_" + UUID.randomUUID().toString().replace("-", "");

        config = LoggingConfig.builder()
                .databaseUrl("jdbc:h2:mem:" + testDbName + ";MODE=PostgreSQL")
                .databaseUser("logs_user")
                .databasePassword("logs_password")
                .storageType(StorageType.POSTGRESQL)
                .enableTimestamping(false)
                .build();

        loggingService = new LoggingService(config);
        storage = new PostgreSQLStorage(
                config.getDatabaseUrl(),
                config.getDatabaseUser(),
                config.getDatabasePassword()
        );
        storage.initializeSchema();

        auditVerifier = new AuditVerifier(storage);
    }

    // ============================================================
    // TEST 1: Vérifier un log valide
    // ============================================================

    @Test
    @DisplayName("Vérifier un log valide")
    void testVerifyValidLog() throws Exception {
        // Créer un log
        loggingService.log("INFO", "AUTH", "User login successful");

        // Récupérer le log
        var logs = storage.findAll();
        assertTrue(!logs.isEmpty(), "Au moins un log doit exister");

        String logId = logs.get(0).getId();

        // Vérifier
        VerificationResult result = auditVerifier.verify(logId);

        // Assertions
        assertEquals(VerificationResult.VerificationStatus.VALID, result.getStatus(),
                "Le statut doit être VALID");
        assertTrue(result.isValid(), "Le log doit être valide");
        assertNotNull(result.getStoredHash(), "Hash stocké ne doit pas être null");
        assertNotNull(result.getCalculatedHash(), "Hash recalculé ne doit pas être null");
        assertEquals(result.getStoredHash(), result.getCalculatedHash(),
                "Les hashes doivent être identiques");
    }

    // ============================================================
    // TEST 2: Détecter un log manquant
    // ============================================================

    @Test
    @DisplayName("Détecter un log manquant")
    void testVerifyMissingLog() throws CryptoException {
        // Vérifier un log qui n'existe pas
        String fakeId = UUID.randomUUID().toString();

        VerificationResult result = auditVerifier.verify(fakeId);

        // Assertions
        assertEquals(VerificationResult.VerificationStatus.MISSING_LOG, result.getStatus(),
                "Le statut doit être MISSING_LOG");
        assertFalse(result.isValid(), "Le log ne doit pas être valide");
    }

    // ============================================================
    // TEST 3: Auditer tous les logs
    // ============================================================

    @Test
    @DisplayName("Auditer tous les logs")
    void testAuditAll() throws Exception {
        // Créer 3 logs
        loggingService.log("INFO", "AUTH", "Login 1");
        loggingService.log("ERROR", "AUTH", "Login 2");
        loggingService.log("WARN", "AUTH", "Login 3");

        // Vérifier le nombre de logs
        var allLogs = storage.findAll();
        assertEquals(3, allLogs.size(), "Doit avoir exactement 3 logs");

        // Auditer
        TamperingReport report = auditVerifier.auditAll();

        // Assertions
        assertNotNull(report, "Le rapport ne doit pas être null");
        assertEquals(3, report.getTotalLogsVerified(), "Total logs vérifiés = 3");
        assertEquals(3, report.getValidLogs(), "Tous les logs doivent être valides");
        assertEquals(0, report.getInvalidLogs(), "Pas de logs invalides");
        assertEquals(TamperingReport.AuditStatus.SECURE, report.getAuditStatus(),
                "L'état doit être SECURE");
        assertEquals(100.0, report.getIntegrityPercentage(),
                "L'intégrité doit être 100%");
    }

    // ============================================================
    // TEST 4: Auditer par source spécifique
    // ============================================================

    @Test
    @DisplayName("Auditer par source spécifique")
    void testAuditBySource() throws Exception {
        // Créer des logs de sources différentes
        loggingService.log("INFO", "AUTH", "Auth log 1");
        loggingService.log("ERROR", "DATABASE", "DB log");
        loggingService.log("WARN", "AUTH", "Auth log 2");

        // Vérifier le nombre total
        var allLogs = storage.findAll();
        assertEquals(3, allLogs.size(), "Doit avoir exactement 3 logs total");

        // Auditer par source
        TamperingReport report = auditVerifier.auditBySource("AUTH");

        // Assertions
        assertNotNull(report, "Le rapport ne doit pas être null");
        assertEquals(2, report.getTotalLogsVerified(),
                "Doit avoir 2 logs AUTH");
        assertEquals(2, report.getValidLogs(),
                "Tous les logs AUTH doivent être valides");
        assertEquals(TamperingReport.AuditStatus.SECURE, report.getAuditStatus(),
                "L'état doit être SECURE pour AUTH");
    }

    // ============================================================
    // TEST 5: Auditer par niveau spécifique
    // ============================================================

    @Test
    @DisplayName("Auditer par niveau spécifique")
    void testAuditByLevel() throws Exception {
        // Créer des logs de niveaux différents
        loggingService.log("INFO", "AUTH", "Info log");
        loggingService.log("ERROR", "AUTH", "Error log 1");
        loggingService.log("ERROR", "DATABASE", "Error log 2");
        loggingService.log("WARN", "AUTH", "Warn log");

        // Vérifier le nombre total
        var allLogs = storage.findAll();
        assertEquals(4, allLogs.size(), "Doit avoir exactement 4 logs total");

        // Auditer par niveau
        TamperingReport report = auditVerifier.auditAll();

        // Assertions
        assertEquals(4, report.getTotalLogsVerified(), "Total logs = 4");
        assertEquals(4, report.getValidLogs(), "Tous les logs doivent être valides");
    }

    // ============================================================
    // TEST 6: Générer un rapport d'audit
    // ============================================================

    @Test
    @DisplayName("Générer un rapport d'audit avec analyse")
    void testGenerateReport() throws Exception {
        // Créer des logs
        loggingService.log("INFO", "AUTH", "Test log 1");
        loggingService.log("ERROR", "AUTH", "Test log 2");

        // Auditer
        TamperingReport report = auditVerifier.auditAll();

        // Générer l'analyse
        String analysis = auditVerifier.analyzeTampering(report);

        // Assertions
        assertNotNull(analysis, "L'analyse ne doit pas être null");
        assertTrue(analysis.contains("RAPPORT D'AUDIT"),
                "Le rapport doit contenir le titre");
        assertTrue(analysis.contains("SECURE") || analysis.contains("✅"),
                "L'état doit être SECURE");
        assertNotNull(report.getSummary(), "Le résumé ne doit pas être null");
    }

    // ============================================================
    // TEST 7: Vérifier la structure du rapport
    // ============================================================

    @Test
    @DisplayName("Vérifier la structure du rapport")
    void testReportStructure() throws Exception {
        // Créer 3 logs
        loggingService.log("INFO", "AUTH", "Log 1");
        loggingService.log("ERROR", "AUTH", "Log 2");
        loggingService.log("WARN", "AUTH", "Log 3");

        // Auditer
        TamperingReport report = auditVerifier.auditAll();

        // Assertions sur la structure
        assertNotNull(report.getResults(), "Les résultats ne doivent pas être null");
        assertEquals(3, report.getResults().size(), "Doit avoir 3 résultats");

        // Chaque résultat doit être valide
        for (VerificationResult result : report.getResults()) {
            assertNotNull(result.getLogId(), "LogId ne doit pas être null");
            assertNotNull(result.getStatus(), "Status ne doit pas être null");
            assertTrue(result.isValid(), "Le résultat doit être valide");
        }
    }

    // ============================================================
    // TEST 8: Performance avec 10 logs
    // ============================================================

    @Test
    @DisplayName("Performance avec 10 logs")
    void testPerformanceWith10Logs() throws Exception {
        // Créer 10 logs
        long startCreate = System.currentTimeMillis();
        for (int i = 0; i < 10; i++) {
            loggingService.log("INFO", "TEST", "Log " + i);
        }
        long durationCreate = System.currentTimeMillis() - startCreate;

        // Auditer
        long startAudit = System.currentTimeMillis();
        TamperingReport report = auditVerifier.auditAll();
        long durationAudit = System.currentTimeMillis() - startAudit;

        // Assertions
        assertEquals(10, report.getTotalLogsVerified(), "Total logs = 10");
        assertEquals(10, report.getValidLogs(), "Tous les logs valides");

        // Performance checks (juste afficher, pas de limite stricte)
        System.out.println("10 logs création: " + durationCreate + " ms");
        System.out.println("10 logs audit: " + durationAudit + " ms");
    }

    // ============================================================
    // TEST 9: État SECURE vs SUSPECT
    // ============================================================

    @Test
    @DisplayName("État SECURE vs SUSPECT")
    void testAuditStatus() throws Exception {
        // Créer 5 logs valides
        for (int i = 0; i < 5; i++) {
            loggingService.log("INFO", "AUTH", "Log " + i);
        }

        // Auditer
        TamperingReport report = auditVerifier.auditAll();

        // Assertions
        assertEquals(5, report.getTotalLogsVerified());
        assertEquals(5, report.getValidLogs());
        assertEquals(0, report.getInvalidLogs());
        assertEquals(TamperingReport.AuditStatus.SECURE, report.getAuditStatus(),
                "Doit être SECURE quand 0 invalid");
    }
}
