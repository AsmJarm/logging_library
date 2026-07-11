import com.optimgov.logging.config.LoggingConfig;
import com.optimgov.logging.config.StorageType;
import com.optimgov.logging.service.LoggingService;

/**
 * Exemple : configurer logging-core et écrire des logs dans une application.
 *
 * Compilation/exécution : ce fichier suppose logging-core sur le classpath
 * (voir docs/guide-integration.md, section 1).
 */
public class ExempleConfigurationEtLog {

    public static void main(String[] args) throws Exception {

        // 1. Configuration : storage PostgreSQL + horodatage RFC 3161 + Merkle tree
        LoggingConfig config = LoggingConfig.builder()
                .storageType(StorageType.POSTGRESQL)
                .databaseUrl("jdbc:postgresql://localhost:5432/audit_db")
                .databaseUser("logs_user")
                .databasePassword(System.getenv("AUDIT_DB_PASSWORD"))
                .enableTimestamping(true)
                .tsaServerUrl("https://timestamp.sectigo.com")
                .enableMerkleTree(true)
                .build();

        // 2. Initialisation du service (une seule instance pour toute l'application)
        LoggingService loggingService = new LoggingService(config);

        // 3. Écriture de logs
        loggingService.log("INFO", "com.example.auth", "User login successful");
        loggingService.log("WARN", "com.example.payment", "Retry attempt 2/3");
        loggingService.log("ERROR", "com.example.payment", "Payment declined: insufficient funds");

        // 4. État courant de l'arbre de Merkle
        System.out.println("Merkle root : " + loggingService.getMerkleRoot());
        System.out.println("Nombre de logs : " + loggingService.getMerkleTreeSize());
    }
}
