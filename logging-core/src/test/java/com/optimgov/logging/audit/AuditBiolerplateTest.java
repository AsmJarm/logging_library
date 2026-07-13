package com.optimgov.logging.audit;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Couvre le code généré par Lombok (@Data, @Builder) sur VerificationResult
 * et TamperingReport : getters/setters, equals/hashCode, toString, et le
 * toString() des builders. Aucune référence circulaire ici, donc tout est
 * sûr à tester exhaustivement.
 */
class AuditBoilerplateTest {

    // ================= VerificationResult : getters/setters =================

    @Test
    void verificationResult_gettersEtSetters_fonctionnent() {
        VerificationResult result = new VerificationResult();

        result.setLogId("log-1");
        result.setStatus(VerificationResult.VerificationStatus.VALID);
        result.setMessage("OK");
        result.setStoredHash("stored");
        result.setCalculatedHash("calculated");
        result.setMerkleProofValid(true);
        result.setVerificationTimestamp(1000L);
        result.setErrorDetails("details");

        assertEquals("log-1", result.getLogId());
        assertEquals(VerificationResult.VerificationStatus.VALID, result.getStatus());
        assertEquals("OK", result.getMessage());
        assertEquals("stored", result.getStoredHash());
        assertEquals("calculated", result.getCalculatedHash());
        assertTrue(result.isMerkleProofValid());
        assertEquals(1000L, result.getVerificationTimestamp());
        assertEquals("details", result.getErrorDetails());
    }

    @Test
    void verificationResult_constructeurAllArgs_fonctionne() {
        VerificationResult result = new VerificationResult(
                "log-1", VerificationResult.VerificationStatus.VALID, "OK",
                "stored", "calculated", true, 1000L, null
        );

        assertEquals("log-1", result.getLogId());
        assertTrue(result.isMerkleProofValid());
    }

    // ================= VerificationResult : equals / hashCode / toString =================

    @Test
    void verificationResult_equals_memeContenu_sontEgaux() {
        VerificationResult result1 = VerificationResult.builder()
                .logId("log-1").status(VerificationResult.VerificationStatus.VALID)
                .storedHash("h").calculatedHash("h").merkleProofValid(true).build();
        VerificationResult result2 = VerificationResult.builder()
                .logId("log-1").status(VerificationResult.VerificationStatus.VALID)
                .storedHash("h").calculatedHash("h").merkleProofValid(true).build();

        assertEquals(result1, result2);
        assertEquals(result1.hashCode(), result2.hashCode());
    }

    @Test
    void verificationResult_equals_contenuDifferent_neSontPasEgaux() {
        VerificationResult result1 = VerificationResult.builder().logId("log-1").build();
        VerificationResult result2 = VerificationResult.builder().logId("log-2").build();

        assertNotEquals(result1, result2);
    }

    @Test
    void verificationResult_equals_avecNull_retourneFalse() {
        VerificationResult result = VerificationResult.builder().logId("log-1").build();

        assertNotEquals(null, result);
    }

    @Test
    void verificationResult_toString_neLevePasException() {
        VerificationResult result = VerificationResult.builder()
                .logId("log-1").status(VerificationResult.VerificationStatus.VALID).build();

        assertDoesNotThrow(result::toString);
        assertNotNull(result.toString());
    }

    @Test
    void verificationResult_builder_toString_neLevePasException() {
        VerificationResult.VerificationResultBuilder builder =
                VerificationResult.builder().logId("log-1");

        assertDoesNotThrow(builder::toString);
    }

    // ================= TamperingReport : getters/setters =================

    @Test
    void tamperingReport_gettersEtSetters_fonctionnent() {
        TamperingReport report = new TamperingReport();
        List<VerificationResult> results = new ArrayList<>();

        report.setReportTimestamp(1000L);
        report.setTotalLogsVerified(10);
        report.setValidLogs(8);
        report.setInvalidLogs(2);
        report.setHashMismatches(1);
        report.setMerkleFailures(1);
        report.setMissingLogs(0);
        report.setResults(results);
        report.setAuditStatus(TamperingReport.AuditStatus.SUSPECT);
        report.setSummary("résumé");

        assertEquals(1000L, report.getReportTimestamp());
        assertEquals(10, report.getTotalLogsVerified());
        assertEquals(8, report.getValidLogs());
        assertEquals(2, report.getInvalidLogs());
        assertEquals(1, report.getHashMismatches());
        assertEquals(1, report.getMerkleFailures());
        assertEquals(0, report.getMissingLogs());
        assertEquals(results, report.getResults());
        assertEquals(TamperingReport.AuditStatus.SUSPECT, report.getAuditStatus());
        assertEquals("résumé", report.getSummary());
    }

    @Test
    void tamperingReport_constructeurAllArgs_fonctionne() {
        TamperingReport report = new TamperingReport(
                1000L, 10, 8, 2, 1, 1, 0, new ArrayList<>(),
                TamperingReport.AuditStatus.SECURE, "résumé"
        );

        assertEquals(10, report.getTotalLogsVerified());
        assertEquals(TamperingReport.AuditStatus.SECURE, report.getAuditStatus());
    }

    // ================= TamperingReport : equals / hashCode / toString =================

    @Test
    void tamperingReport_equals_memeContenu_sontEgaux() {
        TamperingReport report1 = TamperingReport.builder()
                .totalLogsVerified(10).validLogs(10).auditStatus(TamperingReport.AuditStatus.SECURE)
                .build();
        TamperingReport report2 = TamperingReport.builder()
                .totalLogsVerified(10).validLogs(10).auditStatus(TamperingReport.AuditStatus.SECURE)
                .build();

        assertEquals(report1, report2);
        assertEquals(report1.hashCode(), report2.hashCode());
    }

    @Test
    void tamperingReport_equals_contenuDifferent_neSontPasEgaux() {
        TamperingReport report1 = TamperingReport.builder().totalLogsVerified(10).build();
        TamperingReport report2 = TamperingReport.builder().totalLogsVerified(20).build();

        assertNotEquals(report1, report2);
    }

    @Test
    void tamperingReport_equals_avecNull_retourneFalse() {
        TamperingReport report = TamperingReport.builder().totalLogsVerified(10).build();

        assertNotEquals(null, report);
    }

    @Test
    void tamperingReport_toString_neLevePasException() {
        TamperingReport report = TamperingReport.builder()
                .totalLogsVerified(10).auditStatus(TamperingReport.AuditStatus.SECURE).build();

        assertDoesNotThrow(report::toString);
        assertNotNull(report.toString());
    }

    @Test
    void tamperingReport_builder_toString_neLevePasException() {
        TamperingReport.TamperingReportBuilder builder =
                TamperingReport.builder().totalLogsVerified(10);

        assertDoesNotThrow(builder::toString);
    }
}
