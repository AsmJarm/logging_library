package com.optimgov.logging.service;

import com.optimgov.logging.config.LoggingConfig;
import com.optimgov.logging.config.StorageType;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests ciblant spécifiquement les branches peu couvertes de LoggingService :
 * validation du constructeur, stockage non supporté, et le chemin d'erreur
 * RFC 3161 (TSA injoignable -> le log doit continuer sans timestamp).
 *
 * Utilise une base H2 en mémoire en mode PostgreSQL, comme les tests
 * LoggingServiceTest / LoggingServiceMerkleTest existants.
 */
class LoggingServiceConstructorTest {

    private String uniqueH2Url() {
        return "jdbc:h2:mem:test_ctor_" + UUID.randomUUID() + ";MODE=PostgreSQL";
    }

    private LoggingConfig.Builder baseConfig() {
        return LoggingConfig.builder()
                .databaseUrl(uniqueH2Url())
                .databaseUser("logs_user")
                .databasePassword("pwd");
    }

    // ================= Constructeur : validation =================

    @Test
    void constructeur_configNull_lanceIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new LoggingService(null));
    }

    @Test
    void constructeur_storageMongoDB_lanceUnsupportedOperationException() {
        LoggingConfig config = baseConfig()
                .storageType(StorageType.MONGODB)
                .build();

        assertThrows(UnsupportedOperationException.class, () -> new LoggingService(config));
    }

    @Test
    void constructeur_storagePostgreSQL_initialiseSansErreur() throws Exception {
        LoggingConfig config = baseConfig().build();

        LoggingService service = new LoggingService(config);

        assertNotNull(service);
        assertEquals(0, service.getEntryCount());
    }

    // ================= État initial (avant tout log) =================

    @Test
    void getMerkleRoot_avantToutLog_retourneNull() throws Exception {
        LoggingConfig config = baseConfig().build();
        LoggingService service = new LoggingService(config);

        assertNull(service.getMerkleRoot());
    }

    @Test
    void getMerkleTreeSize_avantToutLog_retourneZero() throws Exception {
        LoggingConfig config = baseConfig().build();
        LoggingService service = new LoggingService(config);

        assertEquals(0, service.getMerkleTreeSize());
    }

    // ================= RFC 3161 : TSA injoignable =================

    @Test
    void log_avecTsaInjoignable_neBloquePasEtContinueSansTimestamp() throws Exception {
        // Port 1 en local : personne n'écoute -> connexion refusée immédiatement
        LoggingConfig config = baseConfig()
                .enableTimestamping(true)
                .tsaServerUrl("http://localhost:1/tsc")
                .build();

        LoggingService service = new LoggingService(config);

        // Le log() doit réussir malgré l'échec RFC3161 (catch RFC3161Exception)
        assertDoesNotThrow(() -> service.log("INFO", "TEST", "message de test"));
        assertEquals(1, service.getEntryCount());
    }

    @Test
    void log_sansTimestampingActive_neCreePasDeRfc3161Service() throws Exception {
        LoggingConfig config = baseConfig()
                .enableTimestamping(false)
                .build();

        LoggingService service = new LoggingService(config);

        assertNull(service.getRfc3161Service());
    }

    // ================= Enchaînement de logs : previousHash =================

    @Test
    void log_deuxLogsConsecutifs_chainentViaPreviousHash() throws Exception {
        LoggingConfig config = baseConfig().build();
        LoggingService service = new LoggingService(config);

        service.log("INFO", "TEST", "premier message");
        String firstHash = service.getLastHash();

        service.log("INFO", "TEST", "deuxième message");

        assertNotNull(firstHash);
        assertEquals(2, service.getEntryCount());
        assertNotEquals(firstHash, service.getLastHash());
    }
}
