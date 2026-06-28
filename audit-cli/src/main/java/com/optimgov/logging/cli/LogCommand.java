package com.optimgov.logging.cli;

import com.optimgov.logging.config.LoggingConfig;
import com.optimgov.logging.config.StorageType;
import com.optimgov.logging.service.LoggingService;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

/**
 * Commande: audit log --level INFO --source AUTH "Message"
 */
@Command(
        name = "log",
        description = "Créer un nouveau log",
        mixinStandardHelpOptions = true
)
public class LogCommand implements Runnable {

    @Option(
            names = {"-l", "--level"},
            description = "Niveau de log (INFO, WARN, ERROR)",
            defaultValue = "INFO"
    )
    private String level;

    @Option(
            names = {"-s", "--source"},
            description = "Source du log (ex: AUTH, DATABASE)",
            defaultValue = "CLI"
    )
    private String source;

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

    @Parameters(
            index = "0",
            description = "Message du log"
    )
    private String message;

    @Override
    public void run() {
        try {
            // Configuration
            LoggingConfig config = LoggingConfig.builder()
                    .databaseUrl(dbUrl)
                    .databaseUser(dbUser)
                    .databasePassword(dbPassword)
                    .storageType(StorageType.POSTGRESQL)
                    .enableTimestamping(true)
                    .tsaServerUrl("https://timestamp.sectigo.com")
                    .build();

            // Service
            LoggingService service = new LoggingService(config);

            // Créer le log
            service.log(level, source, message);

            System.out.println("✅ Log créé avec succès!");
            System.out.println("   Niveau: " + level);
            System.out.println("   Source: " + source);
            System.out.println("   Message: " + message);

        } catch (Exception e) {
            System.err.println("❌ Erreur: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }
}