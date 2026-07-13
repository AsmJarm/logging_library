package com.optimgov.logging.cli;

import com.optimgov.logging.config.LoggingConfig;
import com.optimgov.logging.config.StorageType;
import com.optimgov.logging.service.LoggingService;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

/**
 * Commande {@code log} : crée un nouveau log auditable via {@link LoggingService},
 * avec horodatage RFC 3161 activé par défaut (TSA Sectigo).
 *
 * Exemple : {@code audit log --level INFO --source AUTH "Message"}
 */
@Command(
        name = "log",
        description = "Créer un nouveau log",
        mixinStandardHelpOptions = true
)
public class LogCommand implements Runnable {

    /** Niveau du log à créer (INFO, WARN, ERROR). */
    @Option(
            names = {"-l", "--level"},
            description = "Niveau de log (INFO, WARN, ERROR)",
            defaultValue = "INFO"
    )
    private String level;

    /** Composant source du log (ex: AUTH, DATABASE). */
    @Option(
            names = {"-s", "--source"},
            description = "Source du log (ex: AUTH, DATABASE)",
            defaultValue = "CLI"
    )
    private String source;

    /** URL JDBC de la base de données cible. */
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

    /** Message du log à créer (paramètre positionnel requis). */
    @Parameters(
            index = "0",
            description = "Message du log"
    )
    private String message;

    /**
     * Construit un {@link LoggingService} et écrit le log demandé.
     * Affiche une confirmation sur la sortie standard, ou l'erreur sur la sortie d'erreur
     * en la relançant sous forme de {@link RuntimeException}.
     */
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