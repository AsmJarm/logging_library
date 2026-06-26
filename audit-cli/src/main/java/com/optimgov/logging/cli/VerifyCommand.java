package com.optimgov.logging.cli;

import com.optimgov.logging.audit.AuditVerifier;
import com.optimgov.logging.audit.VerificationResult;
import com.optimgov.logging.storage.PostgreSQLStorage;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

/**
 * Commande: audit verify <log-id>
 */
@Command(
        name = "verify",
        description = "Vérifier un log spécifique",
        mixinStandardHelpOptions = true
)
public class VerifyCommand implements Runnable {

    @Parameters(
            index = "0",
            description = "ID du log à vérifier"
    )
    private String logId;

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

            VerificationResult result = verifier.verify(logId);

            System.out.println("\n╔════════════════════════════════════════╗");
            System.out.println("║       RÉSULTAT DE VÉRIFICATION          ║");
            System.out.println("╚════════════════════════════════════════╝\n");

            System.out.println("Log ID: " + result.getLogId());
            System.out.println("Statut: " + (result.isValid() ? "✅ VALIDE" : "❌ INVALIDE"));
            System.out.println("Status: " + result.getStatus());

            if (result.getStoredHash() != null && result.getStoredHash().length() >= 8) {
                System.out.println("Hash stocké: " + result.getStoredHash().substring(0, 8) + "...");
            }
            if (result.getCalculatedHash() != null && result.getCalculatedHash().length() >= 8) {
                System.out.println("Hash recalculé: " + result.getCalculatedHash().substring(0, 8) + "...");
            }

            if (result.getErrorDetails() != null) {
                System.out.println("Détails: " + result.getErrorDetails());
            }

        } catch (Exception e) {
            System.err.println("❌ Erreur: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }
}
