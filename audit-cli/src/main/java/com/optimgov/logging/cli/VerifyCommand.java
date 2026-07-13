package com.optimgov.logging.cli;

import com.optimgov.logging.audit.AuditVerifier;
import com.optimgov.logging.audit.VerificationResult;
import com.optimgov.logging.storage.PostgreSQLStorage;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

/**
 * Commande {@code verify} : vérifie l'intégrité d'un log spécifique via {@link AuditVerifier}
 * (recalcul du hash, vérification de la preuve Merkle) et affiche le résultat.
 *
 * Exemple : {@code audit verify <log-id>}
 */
@Command(
        name = "verify",
        description = "Vérifier un log spécifique",
        mixinStandardHelpOptions = true
)
public class VerifyCommand implements Runnable {

    /** Identifiant (UUID) du log à vérifier (paramètre positionnel requis). */
    @Parameters(
            index = "0",
            description = "ID du log à vérifier"
    )
    private String logId;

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
     * Vérifie le log identifié par {@link #logId} et affiche le résultat
     * (statut, hashes stocké/recalculé, détails d'erreur éventuels).
     */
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
