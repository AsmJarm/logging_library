package com.optimgov.logging.cli;

import com.optimgov.logging.audit.AuditVerifier;
import com.optimgov.logging.audit.TamperingReport;
import com.optimgov.logging.storage.PostgreSQLStorage;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

/**
 * Commande {@code audit-source} : audite tous les logs d'une source donnée via
 * {@link AuditVerifier#auditBySource(String)} et affiche un rapport restreint à cette source.
 *
 * Exemple : {@code audit audit-source AUTH}
 */
@Command(
        name = "audit-source",
        description = "Auditer logs d'une source spécifique",
        mixinStandardHelpOptions = true
)
public class AuditSourceCommand implements Runnable {

    /** Source à auditer (ex: AUTH, DATABASE), paramètre positionnel requis. */
    @Parameters(
            index = "0",
            description = "Source (ex: AUTH, DATABASE)"
    )
    private String source;

    /** URL JDBC de la base de données à interroger. */
    @Option(
            names = {"-u", "--url"},
            description = "URL de la BD",
            defaultValue = "jdbc:postgresql://localhost:5432/audit_db"
    )
    private String dbUrl;

    /** Utilisateur de connexion à la base de données. */
    @Option(
            names = {"-U", "--user"},
            description = "Utilisateur BD",
            defaultValue = "postgres"
    )
    private String dbUser;

    /** Mot de passe de connexion à la base de données. */
    @Option(
            names = {"-P", "--password"},
            description = "Mot de passe BD",
            defaultValue = "postgres"
    )
    private String dbPassword;

    /**
     * Audite tous les logs de {@link #source} et affiche le rapport
     * (total, valides/invalides, % d'intégrité, état, durée).
     */
    @Override
    public void run() {
        try {
            PostgreSQLStorage storage = new PostgreSQLStorage(dbUrl, dbUser, dbPassword);
            AuditVerifier verifier = new AuditVerifier(storage);

            long startTime = System.currentTimeMillis();
            TamperingReport report = verifier.auditBySource(source);
            long duration = System.currentTimeMillis() - startTime;

            System.out.println("\n╔════════════════════════════════════════╗");
            System.out.println("║  Audit de la source: " + String.format("%-18s", source) + "║");
            System.out.println("╚════════════════════════════════════════╝\n");

            System.out.println("📊 RÉSULTATS:");
            System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            System.out.println("Total logs: " + report.getTotalLogsVerified());
            System.out.println("Logs valides: " + report.getValidLogs());
            System.out.println("Logs invalides: " + report.getInvalidLogs());
            System.out.println("Intégrité: " + String.format("%.1f%%", report.getIntegrityPercentage()));
            System.out.println("État: " + report.getAuditStatus());
            System.out.println("Durée: " + duration + " ms");
            System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");

        } catch (Exception e) {
            System.err.println("❌ Erreur: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException(e);
        }
    }
}
