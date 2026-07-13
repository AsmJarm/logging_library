package com.optimgov.logging.audit;

import com.optimgov.logging.crypto.SHA256CryptoEngine;
import com.optimgov.logging.model.LogEntry;
import com.optimgov.logging.storage.LogStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * Tests pour AuditVerifier.
 *
 * LogStorage est mocké avec Mockito : on ne teste pas la vraie base de
 * données ici (déjà couvert côté storage), seulement la logique de
 * détection de tampering d'AuditVerifier.
 *
 * Nécessite dans le pom.xml (scope test) :
 *   - mockito-core
 *   - mockito-junit-jupiter
 */
@ExtendWith(MockitoExtension.class)
class AuditVerifierTest {

    @Mock
    private LogStorage storage;

    private AuditVerifier auditVerifier;
    private final SHA256CryptoEngine crypto = new SHA256CryptoEngine();

    @BeforeEach
    void setUp() {
        auditVerifier = new AuditVerifier(storage);
    }

    private LogEntry buildEntry(String id) {
        return LogEntry.builder()
                .id(id)
                .timestamp(System.nanoTime())
                .level("INFO")
                .source("TEST")
                .message("message de test pour " + id)
                .previousHash(null)
                .build();
    }

    /** Construit un log dont le hash stocké ET la preuve Merkle sont cohérents (donc VALID). */
    private LogEntry buildValidEntry(String id) throws Exception {
        LogEntry entry = buildEntry(id);
        entry.setContentHash(crypto.hash(entry.toHashableString()));
        entry.setMerkleProof("{\"logIndex\":0,\"pathLength\":0,\"valid\":true}");
        entry.setMerkleRoot("racineMerkleValide1234567890");
        return entry;
    }

    // ================= verify() =================

    @Test
    void verify_logInexistant_retourneMissingLog() throws Exception {
        when(storage.findById("inconnu")).thenReturn(Optional.empty());

        VerificationResult result = auditVerifier.verify("inconnu");

        assertEquals(VerificationResult.VerificationStatus.MISSING_LOG, result.getStatus());
        assertFalse(result.isValid());
    }

    @Test
    void verify_hashModifie_retourneHashMismatch() throws Exception {
        LogEntry entry = buildEntry("log-1");
        entry.setContentHash("hashFalsifie1234567890"); // ne correspond pas au vrai calcul
        when(storage.findById("log-1")).thenReturn(Optional.of(entry));

        VerificationResult result = auditVerifier.verify("log-1");

        assertEquals(VerificationResult.VerificationStatus.HASH_MISMATCH, result.getStatus());
        assertFalse(result.isValid());
        assertNotNull(result.getErrorDetails());
    }

    @Test
    void verify_merkleProofManquante_retourneMerkleInvalid() throws Exception {
        LogEntry entry = buildEntry("log-1");
        entry.setContentHash(crypto.hash(entry.toHashableString()));
        // merkleProof et merkleRoot restent null
        when(storage.findById("log-1")).thenReturn(Optional.of(entry));

        VerificationResult result = auditVerifier.verify("log-1");

        assertEquals(VerificationResult.VerificationStatus.MERKLE_INVALID, result.getStatus());
        assertFalse(result.isValid());
    }

    @Test
    void verify_merkleRootManquant_retourneMerkleInvalid() throws Exception {
        LogEntry entry = buildEntry("log-1");
        entry.setContentHash(crypto.hash(entry.toHashableString()));
        entry.setMerkleProof("{\"logIndex\":0}");
        // merkleRoot reste null
        when(storage.findById("log-1")).thenReturn(Optional.of(entry));

        VerificationResult result = auditVerifier.verify("log-1");

        assertEquals(VerificationResult.VerificationStatus.MERKLE_INVALID, result.getStatus());
    }

    @Test
    void verify_logIntegre_retourneValid() throws Exception {
        LogEntry entry = buildValidEntry("log-1");
        when(storage.findById("log-1")).thenReturn(Optional.of(entry));

        VerificationResult result = auditVerifier.verify("log-1");

        assertEquals(VerificationResult.VerificationStatus.VALID, result.getStatus());
        assertTrue(result.isValid());
    }

    @Test
    void verify_erreurStorage_retourneStatutError() throws Exception {
        when(storage.findById("log-1")).thenThrow(new RuntimeException("BD indisponible"));

        VerificationResult result = auditVerifier.verify("log-1");

        assertEquals(VerificationResult.VerificationStatus.ERROR, result.getStatus());
        assertNotNull(result.getErrorDetails());
    }

    // ================= auditAll() =================

    @Test
    void auditAll_aucunLog_statutSecure() throws Exception {
        when(storage.findAll()).thenReturn(List.of());

        TamperingReport report = auditVerifier.auditAll();

        assertEquals(0, report.getTotalLogsVerified());
        assertEquals(TamperingReport.AuditStatus.SECURE, report.getAuditStatus());
    }

    @Test
    void auditAll_tousLogsValides_statutSecure() throws Exception {
        LogEntry e1 = buildValidEntry("log-1");
        LogEntry e2 = buildValidEntry("log-2");
        when(storage.findAll()).thenReturn(List.of(e1, e2));
        when(storage.findById("log-1")).thenReturn(Optional.of(e1));
        when(storage.findById("log-2")).thenReturn(Optional.of(e2));

        TamperingReport report = auditVerifier.auditAll();

        assertEquals(2, report.getValidLogs());
        assertEquals(0, report.getInvalidLogs());
        assertEquals(TamperingReport.AuditStatus.SECURE, report.getAuditStatus());
    }

    @Test
    void auditAll_peuDeLogsInvalides_statutSuspect() throws Exception {
        // 1 invalide sur 20 = 5% <= 10% -> SUSPECT
        List<LogEntry> entries = new ArrayList<>();
        for (int i = 0; i < 19; i++) {
            LogEntry e = buildValidEntry("log-" + i);
            entries.add(e);
            when(storage.findById("log-" + i)).thenReturn(Optional.of(e));
        }
        LogEntry invalide = buildEntry("log-invalide");
        invalide.setContentHash("hashCasse1234567890");
        entries.add(invalide);
        when(storage.findById("log-invalide")).thenReturn(Optional.of(invalide));
        when(storage.findAll()).thenReturn(entries);

        TamperingReport report = auditVerifier.auditAll();

        assertEquals(19, report.getValidLogs());
        assertEquals(1, report.getInvalidLogs());
        assertEquals(1, report.getHashMismatches());
        assertEquals(TamperingReport.AuditStatus.SUSPECT, report.getAuditStatus());
    }

    @Test
    void auditAll_beaucoupDeLogsInvalides_statutCompromised() throws Exception {
        // 5 invalides sur 5 = 100% -> COMPROMISED
        List<LogEntry> entries = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            LogEntry e = buildEntry("log-" + i);
            e.setContentHash("hashCasse" + i);
            entries.add(e);
            when(storage.findById("log-" + i)).thenReturn(Optional.of(e));
        }
        when(storage.findAll()).thenReturn(entries);

        TamperingReport report = auditVerifier.auditAll();

        assertEquals(5, report.getInvalidLogs());
        assertEquals(5, report.getHashMismatches());
        assertEquals(TamperingReport.AuditStatus.COMPROMISED, report.getAuditStatus());
    }

    @Test
    void auditAll_echecMerkle_estComptabiliseSeparementDesHashMismatches() throws Exception {
        LogEntry e = buildEntry("log-1");
        e.setContentHash(crypto.hash(e.toHashableString())); // hash OK
        // pas de merkleProof -> MERKLE_INVALID, pas HASH_MISMATCH
        when(storage.findAll()).thenReturn(List.of(e));
        when(storage.findById("log-1")).thenReturn(Optional.of(e));

        TamperingReport report = auditVerifier.auditAll();

        assertEquals(1, report.getMerkleFailures());
        assertEquals(0, report.getHashMismatches());
    }

    // ================= auditBySource() =================

    @Test
    void auditBySource_tousValides_statutSecure() throws Exception {
        LogEntry e = buildValidEntry("log-1");
        when(storage.findBySource("AUTH")).thenReturn(List.of(e));
        when(storage.findById("log-1")).thenReturn(Optional.of(e));

        TamperingReport report = auditVerifier.auditBySource("AUTH");

        assertEquals(1, report.getValidLogs());
        assertEquals(TamperingReport.AuditStatus.SECURE, report.getAuditStatus());
    }

    @Test
    void auditBySource_avecLogInvalide_statutSuspect() throws Exception {
        LogEntry e = buildEntry("log-1");
        e.setContentHash("hashCasse1234567890");
        when(storage.findBySource("AUTH")).thenReturn(List.of(e));
        when(storage.findById("log-1")).thenReturn(Optional.of(e));

        TamperingReport report = auditVerifier.auditBySource("AUTH");

        assertEquals(1, report.getInvalidLogs());
        assertEquals(TamperingReport.AuditStatus.SUSPECT, report.getAuditStatus());
    }

    // ================= analyzeTampering() =================

    @Test
    void analyzeTampering_aucuneAnomalie_neListePasDAnomalies() {
        TamperingReport report = TamperingReport.builder()
                .totalLogsVerified(1)
                .validLogs(1)
                .invalidLogs(0)
                .auditStatus(TamperingReport.AuditStatus.SECURE)
                .build();
        report.setSummary(report.generateSummary());

        String analysis = auditVerifier.analyzeTampering(report);

        assertFalse(analysis.contains("ANOMALIES DÉTECTÉES"));
    }

    @Test
    void analyzeTampering_avecAnomalies_lesListeAvecDetails() {
        VerificationResult invalide = VerificationResult.builder()
                .logId("log-invalide-1234567890")
                .status(VerificationResult.VerificationStatus.HASH_MISMATCH)
                .storedHash("a")
                .calculatedHash("b")
                .merkleProofValid(false)
                .errorDetails("Détail de l'anomalie")
                .build();

        TamperingReport report = TamperingReport.builder()
                .totalLogsVerified(1)
                .validLogs(0)
                .invalidLogs(1)
                .auditStatus(TamperingReport.AuditStatus.SUSPECT)
                .build();
        report.addResult(invalide);
        report.setSummary(report.generateSummary());

        String analysis = auditVerifier.analyzeTampering(report);

        assertTrue(analysis.contains("ANOMALIES DÉTECTÉES"));
        assertTrue(analysis.contains("Détail de l'anomalie"));
    }
}
