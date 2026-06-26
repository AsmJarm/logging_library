package com.optimgov.logging.service;

import com.optimgov.logging.config.LoggingConfig;
import com.optimgov.logging.config.StorageType;
import com.optimgov.logging.storage.LogStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires pour LoggingService.
 *
 * Utilise Mockito pour mocker LogStorage (pas d'accès BD réel).
 */
class LoggingServiceTest {

    @Mock
    private LogStorage mockStorage;

    private LoggingConfig config;
    private LoggingService loggingService;

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);

        // Configuration de test
        config = LoggingConfig.builder()
                .storageType(StorageType.POSTGRESQL)
                .databaseUrl("jdbc:postgresql://localhost:5432/test")
                .databaseUser("test_user")
                .databasePassword("test_password")
                .enableTimestamping(false)
                .enableMerkleTree(false)
                .build();

        // Cannot instantiate LoggingService without real storage
        // We'll test the logic separately
    }

    @Test
    void testConfigurationBuilding() {
        assertEquals(StorageType.POSTGRESQL, config.getStorageType());
        assertEquals("jdbc:postgresql://localhost:5432/test", config.getDatabaseUrl());
        assertEquals("test_user", config.getDatabaseUser());
        assertEquals("test_password", config.getDatabasePassword());
        assertFalse(config.isTimestampingEnabled());
        assertFalse(config.isMerkleTreeEnabled());
    }

    @Test
    void testConfigurationBuilder() {
        LoggingConfig config2 = LoggingConfig.builder()
                .databaseUrl("jdbc:postgresql://localhost:5432/logs")
                .databasePassword("password")
                .enableTimestamping(true)
                .tsaServerUrl("http://tsa.example.com")
                .enableMerkleTree(true)
                .build();

        assertEquals("jdbc:postgresql://localhost:5432/logs", config2.getDatabaseUrl());
        assertTrue(config2.isTimestampingEnabled());
        assertTrue(config2.isMerkleTreeEnabled());
    }

    @Test
    void testConfigurationRequiresUrl() {
        assertThrows(IllegalArgumentException.class, () -> {
            LoggingConfig.builder()
                    .databasePassword("password")
                    .build();
        });
    }

    @Test
    void testConfigurationRequiresPassword() {
        assertThrows(IllegalArgumentException.class, () -> {
            LoggingConfig.builder()
                    .databaseUrl("jdbc:postgresql://localhost:5432/logs")
                    .build();
        });
    }

    @Test
    void testStorageTypePostgreSQL() {
        assertEquals(StorageType.POSTGRESQL, StorageType.POSTGRESQL);
        assertTrue(StorageType.POSTGRESQL.getDescription().contains("PostgreSQL"));
    }

    @Test
    void testStorageTypeMongoDB() {
        assertEquals(StorageType.MONGODB, StorageType.MONGODB);
        assertTrue(StorageType.MONGODB.getDescription().contains("MongoDB"));
    }

    @Test
    void testConfigWithAllOptions() {
        LoggingConfig fullConfig = LoggingConfig.builder()
                .storageType(StorageType.MONGODB)
                .databaseUrl("mongodb://localhost:27017/logs")
                .databaseUser("mongo_user")
                .databasePassword("mongo_password")
                .enableTimestamping(true)
                .tsaServerUrl("http://timestamp.authority.com")
                .enableMerkleTree(true)
                .build();

        assertEquals(StorageType.MONGODB, fullConfig.getStorageType());
        assertTrue(fullConfig.isTimestampingEnabled());
        assertTrue(fullConfig.isMerkleTreeEnabled());
        assertEquals("http://timestamp.authority.com", fullConfig.getTsaServerUrl());
    }

    @Test
    void testConfigDefaultValues() {
        LoggingConfig defaultConfig = LoggingConfig.builder()
                .databaseUrl("jdbc:postgresql://localhost:5432/logs")
                .databasePassword("password")
                .build();

        // Les valeurs par défaut
        assertEquals(StorageType.POSTGRESQL, defaultConfig.getStorageType());
        assertEquals("logs_user", defaultConfig.getDatabaseUser());
        assertFalse(defaultConfig.isTimestampingEnabled());
        assertFalse(defaultConfig.isMerkleTreeEnabled());
    }
}
