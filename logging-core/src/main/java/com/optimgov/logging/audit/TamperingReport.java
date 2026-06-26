package com.optimgov.logging.audit;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.ArrayList;
import java.util.List;

/**
 * Rapport global d'audit.
 *
 * Contient:
 * - Nombre de logs vérifiés
 * - Nombre de logs invalides
 * - Détails des anomalies
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TamperingReport {

    /** Timestamp du rapport */
    private long reportTimestamp;

    /** Nombre total de logs vérifiés */
    private int totalLogsVerified;

    /** Nombre de logs valides */
    private int validLogs;

    /** Nombre de logs invalides (tampering détecté) */
    private int invalidLogs;

    /** Nombre de logs avec hash modifié */
    private int hashMismatches;

    /** Nombre de logs avec preuve Merkle invalide */
    private int merkleFailures;

    /** Nombre de logs manquants */
    private int missingLogs;

    /** Détails de chaque vérification */
    private List<VerificationResult> results;

    /** État global du système */
    private AuditStatus auditStatus;

    /** Message résumé */
    private String summary;

    /**
     * État global du système.
     */
    public enum AuditStatus {
        SECURE("✅ SECURE - Tous les logs sont intègres"),
        SUSPECT("⚠️ SUSPECT - Quelques anomalies détectées"),
        COMPROMISED("❌ COMPROMISED - Tampering massif détecté"),
        ERROR("❌ ERROR - Erreur lors de l'audit");

        private final String displayName;

        AuditStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    /**
     * Ajoute un résultat de vérification.
     */
    public void addResult(VerificationResult result) {
        if (results == null) {
            results = new ArrayList<>();
        }
        results.add(result);
    }

    /**
     * Calcule le pourcentage de logs intègres.
     */
    public double getIntegrityPercentage() {
        if (totalLogsVerified == 0) return 0;
        return (validLogs * 100.0) / totalLogsVerified;
    }

    /**
     * Génère un résumé textuel.
     */
    public String generateSummary() {
        return String.format(
                "%s\n" +
                        "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n" +
                        "Total logs vérifiés: %d\n" +
                        "Logs valides: %d ✅\n" +
                        "Logs invalides: %d ❌\n" +
                        "Intégrité: %.2f%%\n" +
                        "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
                auditStatus.getDisplayName(),
                totalLogsVerified,
                validLogs,
                invalidLogs,
                getIntegrityPercentage()
        );
    }
}
