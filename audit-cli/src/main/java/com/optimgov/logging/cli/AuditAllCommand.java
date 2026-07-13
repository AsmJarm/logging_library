package com.optimgov.logging.cli;

import com.optimgov.logging.audit.AuditVerifier;
import com.optimgov.logging.audit.TamperingReport;
import com.optimgov.logging.audit.VerificationResult;
import com.optimgov.logging.storage.PostgreSQLStorage;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

/**
 * Commande {@code audit-all} : audite tous les logs de la base et affiche
 * un rapport global d'intégrité (statistiques, état SECURE/SUSPECT/COMPROMISED,
 * détail des logs invalides).
 *
 * Exemple : {@code audit audit-all -u jdbc:postgresql://localhost:5432/audit_db}
 */
@Command(
        name = "audit-all",
        description = "Auditer tous les logs",
        mixinStandardHelpOptions = true
)
public class AuditAllCommand implements Runnable {

    /** URL JDBC de la base de données à auditer. */
    @Option(names = {"-u", "--url"}, defaultValue = "jdbc:postgresql://localhost:5432/audit_db")
    private String dbUrl;

    /** Utilisateur de connexion à la base de données. */
    @Option(names = {"-U", "--user"}, defaultValue = "postgres")
    private String dbUser;

    /** Mot de passe de connexion à la base de données. */
    @Option(names = {"-P", "--password"}, defaultValue = "postgres")
    private String dbPassword;

    /**
     * Exécute l'audit complet et affiche le rapport sur la sortie standard.
     * Toute erreur (connexion, audit) est affichée sur la sortie d'erreur.
     */
    @Override
    public void run() {
        try {
            PostgreSQLStorage storage = new PostgreSQLStorage(dbUrl, dbUser, dbPassword);
            AuditVerifier verifier = new AuditVerifier(storage);

            long startTime = System.currentTimeMillis();
            TamperingReport report = verifier.auditAll();
            long duration = System.currentTimeMillis() - startTime;

            // ============ RÉSUMÉ GLOBAL ============
            System.out.println("\n╔════════════════════════════════════════════╗");
            System.out.println("║        RAPPORT D'AUDIT GLOBAL               ║");
            System.out.println("╚════════════════════════════════════════════╝\n");

            System.out.println("📊 STATISTIQUES:");
            System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            System.out.println("Total logs vérifiés : " + report.getTotalLogsVerified());
            System.out.println("Logs valides        : " + report.getValidLogs() + " ✅");
            System.out.println("Logs invalides      : " + report.getInvalidLogs() + " ❌");
            System.out.printf("Intégrité           : %.1f%%%n", report.getIntegrityPercentage());
            System.out.println("État                : " + report.getAuditStatus());
            System.out.println("Durée               : " + duration + " ms");
            System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");

            // ============ DÉTAIL DES LOGS INVALIDES ============
            if (report.getInvalidLogs() > 0) {
                System.out.println("\n🚨 LOGS INVALIDES DÉTECTÉS:");
                System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");

                int count = 0;
                for (VerificationResult result : report.getResults()) {
                    if (!result.isValid()) {
                        count++;
                        System.out.println("\n[" + count + "] Log ID: " + result.getLogId());
                        System.out.println("    Statut  : " + result.getStatus());
                        System.out.println("    Problème: " + result.getMessage());

                        if (result.getStoredHash() != null) {
                            System.out.println("    Hash stocké   : " + result.getStoredHash().substring(0, 16) + "...");
                        }
                        if (result.getCalculatedHash() != null) {
                            System.out.println("    Hash recalculé: " + result.getCalculatedHash().substring(0, 16) + "...");
                        }
                        if (result.getErrorDetails() != null) {
                            System.out.println("    Détails: " + result.getErrorDetails());
                        }
                        System.out.println("    ─────────────────────────────────");
                    }
                }

                System.out.println("\n⚠️  ACTION REQUISE: " + report.getInvalidLogs() +
                        " log(s) ont été modifiés!");

            } else {
                System.out.println("\n✅ Tous les logs sont intègres - Aucune anomalie détectée!");
            }

        } catch (Exception e) {
            System.err.println("❌ Erreur: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
