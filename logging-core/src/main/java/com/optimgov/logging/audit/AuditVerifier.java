package com.optimgov.logging.audit;

import com.optimgov.logging.crypto.CryptoEngine;
import com.optimgov.logging.crypto.SHA256CryptoEngine;
import com.optimgov.logging.crypto.CryptoException;
import com.optimgov.logging.merkle.MerkleProof;
import com.optimgov.logging.model.LogEntry;
import com.optimgov.logging.storage.LogStorage;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;

import java.util.List;

/**
 * Vérificateur d'audit pour détecter les modifications de logs.
 *
 * Responsabilités:
 * 1. Charger les logs de la BD
 * 2. Recalculer les hashes
 * 3. Vérifier les preuves Merkle
 * 4. Détecter le tampering
 * 5. Générer des rapports
 */
@Slf4j
public class AuditVerifier {

    private final LogStorage storage;
    private final CryptoEngine cryptoEngine;

    /**
     * Constructeur.
     */
    public AuditVerifier(LogStorage storage) {
        this.storage = storage;
        this.cryptoEngine = new SHA256CryptoEngine();
    }

    // ============================================================
    // Helper: Affichage sécurisé des hashes
    // ============================================================

    /**
     * Affiche les 8 premiers caractères du hash de façon sécurisée.
     */
    private String hashDisplay(String hash) {
        if (hash == null || hash.isEmpty()) {
            return "[EMPTY]";
        }
        if (hash.length() >= 8) {
            return hash.substring(0, 8) + "...";
        }
        return hash;
    }

    // ============================================================
    // Vérifier UN log spécifique
    // ============================================================

    /**
     * Vérifie qu'un log n'a pas changé.
     *
     * @param logId ID du log à vérifier
     * @return résultat de vérification
     */
    public VerificationResult verify(String logId) throws CryptoException {
        log.info("Vérification du log: {}", logId);

        try {
            // Étape 1: Charger le log
            var logOptional = storage.findById(logId);
            if (logOptional.isEmpty()) {
                log.warn("❌ Log non trouvé: {}", logId);
                return VerificationResult.builder()
                        .logId(logId)
                        .status(VerificationResult.VerificationStatus.MISSING_LOG)
                        .message("Log not found in database")
                        .verificationTimestamp(System.currentTimeMillis())
                        .build();
            }

            LogEntry logEntry = logOptional.get();

            // Étape 2: Recalculer le hash
            String calculatedHash = cryptoEngine.hash(logEntry.toHashableString());
            String storedHash = logEntry.getContentHash();

            // ✅ Affichage sécurisé
            log.debug("Hash stocké: {}", hashDisplay(storedHash));
            log.debug("Hash recalculé: {}", hashDisplay(calculatedHash));

            // Étape 3: Comparer les hashes
            if (!storedHash.equals(calculatedHash)) {
                log.error("❌ TAMPERING DÉTECTÉ! Hash mismatch pour log {}", logId);
                return VerificationResult.builder()
                        .logId(logId)
                        .status(VerificationResult.VerificationStatus.HASH_MISMATCH)
                        .message("Hash mismatch: log has been modified")
                        .storedHash(storedHash)
                        .calculatedHash(calculatedHash)
                        .merkleProofValid(false)
                        .verificationTimestamp(System.currentTimeMillis())
                        .errorDetails("Expected: " + hashDisplay(storedHash) +
                                ", Got: " + hashDisplay(calculatedHash))
                        .build();
            }

            // Étape 4: Vérifier la preuve Merkle
            boolean merkleValid = verifyMerkleProof(logEntry);

            if (!merkleValid) {
                log.error("❌ TAMPERING DÉTECTÉ! Merkle proof invalide pour log {}", logId);
                return VerificationResult.builder()
                        .logId(logId)
                        .status(VerificationResult.VerificationStatus.MERKLE_INVALID)
                        .message("Merkle proof is invalid")
                        .storedHash(storedHash)
                        .calculatedHash(calculatedHash)
                        .merkleProofValid(false)
                        .verificationTimestamp(System.currentTimeMillis())
                        .errorDetails("Merkle tree proof validation failed")
                        .build();
            }

            // Étape 5: Tout est bon!
            log.info("✅ Log {} est valide et intègre", logId);
            return VerificationResult.builder()
                    .logId(logId)
                    .status(VerificationResult.VerificationStatus.VALID)
                    .message("Log is valid and has not been modified")
                    .storedHash(storedHash)
                    .calculatedHash(calculatedHash)
                    .merkleProofValid(true)
                    .verificationTimestamp(System.currentTimeMillis())
                    .build();

        } catch (Exception e) {
            log.error("❌ Erreur lors de la vérification: {}", e.getMessage());
            return VerificationResult.builder()
                    .logId(logId)
                    .status(VerificationResult.VerificationStatus.ERROR)
                    .message("Verification error: " + e.getMessage())
                    .verificationTimestamp(System.currentTimeMillis())
                    .errorDetails(e.toString())
                    .build();
        }
    }

    // ============================================================
    // Vérifier TOUS les logs
    // ============================================================

    /**
     * Audite TOUS les logs et génère un rapport.
     *
     * @return rapport global d'audit
     */
    public TamperingReport auditAll() throws Exception {
        log.info("🔍 Audit complet en cours...");

        long startTime = System.currentTimeMillis();

        // Charger tous les logs
        List<LogEntry> allLogs = storage.findAll();
        log.info("Total de logs à auditer: {}", allLogs.size());

        // Initialiser le rapport
        TamperingReport report = TamperingReport.builder()
                .reportTimestamp(System.currentTimeMillis())
                .totalLogsVerified(allLogs.size())
                .build();

        int validCount = 0;
        int invalidCount = 0;
        int hashMismatchCount = 0;
        int merkleFailureCount = 0;

        // Vérifier chaque log
        for (LogEntry log : allLogs) {
            VerificationResult result = verify(log.getId());
            report.addResult(result);

            if (result.isValid()) {
                validCount++;
            } else {
                invalidCount++;

                switch (result.getStatus()) {
                    case HASH_MISMATCH:
                        hashMismatchCount++;
                        break;
                    case MERKLE_INVALID:
                        merkleFailureCount++;
                        break;
                    default:
                        break;
                }
            }
        }

        // Calculer l'état global
        TamperingReport.AuditStatus auditStatus;
        if (invalidCount == 0) {
            auditStatus = TamperingReport.AuditStatus.SECURE;
        } else if (invalidCount <= allLogs.size() * 0.1) {  // Moins de 10%
            auditStatus = TamperingReport.AuditStatus.SUSPECT;
        } else {
            auditStatus = TamperingReport.AuditStatus.COMPROMISED;
        }

        // Remplir les statistiques
        report.setValidLogs(validCount);
        report.setInvalidLogs(invalidCount);
        report.setHashMismatches(hashMismatchCount);
        report.setMerkleFailures(merkleFailureCount);
        report.setAuditStatus(auditStatus);
        report.setSummary(report.generateSummary());

        long duration = System.currentTimeMillis() - startTime;
        log.info("✅ Audit terminé en {} ms", duration);

        return report;
    }

    // ============================================================
    // Vérifier une source spécifique
    // ============================================================

    /**
     * Audite tous les logs d'une source spécifique.
     *
     * @param source source (ex: "AUTH", "DATABASE")
     * @return rapport d'audit pour cette source
     */
    public TamperingReport auditBySource(String source) throws Exception {
        log.info("🔍 Audit de la source: {}", source);

        List<LogEntry> logsFromSource = storage.findBySource(source);
        log.info("Logs trouvés pour source {}: {}", source, logsFromSource.size());

        // Initialiser le rapport
        TamperingReport report = TamperingReport.builder()
                .reportTimestamp(System.currentTimeMillis())
                .totalLogsVerified(logsFromSource.size())
                .build();

        int validCount = 0;
        int invalidCount = 0;

        // Vérifier chaque log
        for (LogEntry log : logsFromSource) {
            VerificationResult result = verify(log.getId());
            report.addResult(result);

            if (result.isValid()) {
                validCount++;
            } else {
                invalidCount++;
            }
        }

        report.setValidLogs(validCount);
        report.setInvalidLogs(invalidCount);
        report.setAuditStatus(invalidCount == 0
                ? TamperingReport.AuditStatus.SECURE
                : TamperingReport.AuditStatus.SUSPECT);
        report.setSummary(report.generateSummary());

        return report;
    }

    // ============================================================
    // Vérifier la preuve Merkle
    // ============================================================

    /**
     * Vérifie la preuve Merkle d'un log.
     *
     * Pour l'instant, c'est une vérification simplifiée.
     * Avec l'implémentation complète du Merkle Tree, ce serait:
     * proof.verify(logEntry.getContentHash())
     */
    private boolean verifyMerkleProof(LogEntry logEntry) {
        // Vérification simplifiée: vérifier que merkleProof existe
        if (logEntry.getMerkleProof() == null || logEntry.getMerkleProof().isEmpty()) {
            log.debug("⚠️ Merkle proof manquant pour log {}", logEntry.getId());
            return false;
        }

        if (logEntry.getMerkleRoot() == null || logEntry.getMerkleRoot().isEmpty()) {
            log.debug("⚠️ Merkle root manquant pour log {}", logEntry.getId());
            return false;
        }

        log.debug("✅ Merkle proof présent pour log {}", logEntry.getId());
        return true;
    }

    // ============================================================
    // Détecter le tampering
    // ============================================================

    /**
     * Analyse les résultats d'audit et génère un rapport de tampering.
     *
     * @param report rapport d'audit
     * @return résumé du tampering détecté
     */
    public String analyzeTampering(TamperingReport report) {
        StringBuilder analysis = new StringBuilder();

        analysis.append("\n╔════════════════════════════════════════════╗\n");
        analysis.append("║          RAPPORT D'AUDIT DE SÉCURITÉ          ║\n");
        analysis.append("╚════════════════════════════════════════════╝\n\n");

        analysis.append(report.getSummary()).append("\n\n");

        if (report.getInvalidLogs() > 0) {
            analysis.append("⚠️ ANOMALIES DÉTECTÉES:\n");
            analysis.append("━━━━━━━━━━━━━━━━━━━━━━\n");

            for (VerificationResult result : report.getResults()) {
                if (!result.isValid()) {
                    analysis.append(String.format(
                            "❌ Log %s: %s\n",
                            hashDisplay(result.getLogId()),
                            result.getStatus().getDisplayName()
                    ));
                    if (result.getErrorDetails() != null) {
                        analysis.append("   → ").append(result.getErrorDetails()).append("\n");
                    }
                }
            }
        }

        return analysis.toString();
    }
}
