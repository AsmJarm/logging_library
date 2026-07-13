package com.optimgov.logging.audit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TamperingReportTest {

    @Test
    void addResult_surListeNulle_initialiseLaListe() {
        TamperingReport report = TamperingReport.builder().build();
        assertNull(report.getResults());

        report.addResult(VerificationResult.builder()
                .status(VerificationResult.VerificationStatus.VALID)
                .build());

        assertEquals(1, report.getResults().size());
    }

    @Test
    void addResult_surListeExistante_ajouteALaSuite() {
        TamperingReport report = TamperingReport.builder().build();

        report.addResult(VerificationResult.builder().build());
        report.addResult(VerificationResult.builder().build());

        assertEquals(2, report.getResults().size());
    }

    @Test
    void getIntegrityPercentage_zeroLogVerifie_retourneZero() {
        TamperingReport report = TamperingReport.builder()
                .totalLogsVerified(0)
                .build();

        assertEquals(0, report.getIntegrityPercentage());
    }

    @Test
    void getIntegrityPercentage_calculCorrect() {
        TamperingReport report = TamperingReport.builder()
                .totalLogsVerified(4)
                .validLogs(3)
                .build();

        assertEquals(75.0, report.getIntegrityPercentage());
    }

    @Test
    void getIntegrityPercentage_touslogsValides_retourneCent() {
        TamperingReport report = TamperingReport.builder()
                .totalLogsVerified(10)
                .validLogs(10)
                .build();

        assertEquals(100.0, report.getIntegrityPercentage());
    }

    @Test
    void generateSummary_contientLesInformationsClefs() {
        TamperingReport report = TamperingReport.builder()
                .auditStatus(TamperingReport.AuditStatus.SECURE)
                .totalLogsVerified(10)
                .validLogs(10)
                .invalidLogs(0)
                .build();

        String summary = report.generateSummary();

        assertTrue(summary.contains("Total logs vérifiés: 10"));
        assertTrue(summary.contains("Logs valides: 10"));
        assertTrue(summary.contains("Logs invalides: 0"));
        assertTrue(summary.contains("100.00%"));
    }

    @Test
    void auditStatus_getDisplayName_retourneLeLibelleAttendu() {
        assertTrue(TamperingReport.AuditStatus.SECURE.getDisplayName().contains("SECURE"));
        assertTrue(TamperingReport.AuditStatus.SUSPECT.getDisplayName().contains("SUSPECT"));
        assertTrue(TamperingReport.AuditStatus.COMPROMISED.getDisplayName().contains("COMPROMISED"));
        assertTrue(TamperingReport.AuditStatus.ERROR.getDisplayName().contains("ERROR"));
    }
}