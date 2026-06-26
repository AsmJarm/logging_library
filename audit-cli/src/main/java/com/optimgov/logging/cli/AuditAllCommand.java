package com.optimgov.logging.cli;

import com.optimgov.logging.audit.AuditVerifier;
import com.optimgov.logging.audit.TamperingReport;
import com.optimgov.logging.storage.PostgreSQLStorage;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

/**
 * Commande: audit audit-all
 */
@Command(
        name = "audit-all",
        description = "Auditer tous les logs",
        mixinStandardHelpOptions = true
)
public class AuditAllCommand implements Runnable {

    @Option(
            names = {"-u", "--url"},
            description = "URL de la BD",
            defaultValue = "jdbc:postgresql://localhost:5432/audit_db"
    )
    private String dbUrl;

    @Option(
            names = {"-U", "--user"},
            description = "Utilisateur BD",
            defaultValue = "postgres"
    )
    private String dbUser;

    @Option(
            names = {"-P", "--password"},
            description = "Mot de passe BD",
            defaultValue = "postgres"
    )
    private String dbPassword;

    @Override
    public void run() {
        try {
            PostgreSQLStorage storage = new PostgreSQLStorage(dbUrl, dbUser, dbPassword);
            AuditVerifier verifier = new AuditVerifier(storage);

            long startTime = System.currentTimeMillis();
            TamperingReport report = verifier.auditAll();
            long duration = System.currentTimeMillis() - startTime;

            System.out.println("\n" + verifier.analyzeTampering(report));

            System.out.println("\n📊 STATISTIQUES:");
            System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            System.out.println("Total logs vérifiés: " + report.getTotalLogsVerified());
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
