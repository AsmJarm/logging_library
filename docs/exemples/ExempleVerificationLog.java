import com.optimgov.logging.audit.AuditVerifier;
import com.optimgov.logging.audit.VerificationResult;
import com.optimgov.logging.storage.LogStorage;
import com.optimgov.logging.storage.PostgreSQLStorage;

/**
 * Exemple : vérifier programmatiquement l'intégrité d'un log précis,
 * sans passer par le CLI audit-cli.
 */
public class ExempleVerificationLog {

    public static void main(String[] args) throws Exception {

        String logId = args.length > 0 ? args[0] : "550e8400-e29b-41d4-a716-446655440000";

        LogStorage storage = new PostgreSQLStorage(
                "jdbc:postgresql://localhost:5432/audit_db",
                "logs_user",
                System.getenv("AUDIT_DB_PASSWORD")
        );

        AuditVerifier verifier = new AuditVerifier(storage);
        VerificationResult result = verifier.verify(logId);

        if (result.isValid()) {
            System.out.println("Log " + logId + " est intègre.");
        } else {
            System.out.println("ALERTE — Log " + logId + " invalide : " + result.getStatus());
            System.out.println("Détails : " + result.getErrorDetails());

            switch (result.getStatus()) {
                case HASH_MISMATCH:
                    System.out.println("→ Le contenu du log a été modifié après écriture.");
                    break;
                case MERKLE_INVALID:
                    System.out.println("→ La preuve d'inclusion Merkle est incohérente.");
                    break;
                case MISSING_LOG:
                    System.out.println("→ Ce log n'existe plus en base.");
                    break;
                default:
                    System.out.println("→ Erreur technique pendant la vérification.");
            }
        }
    }
}
