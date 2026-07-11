import com.optimgov.logging.audit.AuditVerifier;
import com.optimgov.logging.audit.TamperingReport;
import com.optimgov.logging.storage.LogStorage;
import com.optimgov.logging.storage.PostgreSQLStorage;

/**
 * Exemple : lancer un audit complet et réagir selon l'état global
 * (utile pour intégrer un contrôle d'intégrité dans un job planifié).
 */
public class ExempleAuditProgrammatique {

    public static void main(String[] args) throws Exception {

        LogStorage storage = new PostgreSQLStorage(
                "jdbc:postgresql://localhost:5432/audit_db",
                "logs_user",
                System.getenv("AUDIT_DB_PASSWORD")
        );

        AuditVerifier verifier = new AuditVerifier(storage);
        TamperingReport report = verifier.auditAll();

        System.out.println(report.getSummary());

        switch (report.getAuditStatus()) {
            case SECURE:
                System.out.println("Aucune action requise.");
                break;

            case SUSPECT:
                System.out.println("Anomalies isolées détectées — investigation recommandée :");
                report.getResults().stream()
                        .filter(r -> !r.isValid())
                        .forEach(r -> System.out.println("  - " + r.getLogId() + " : " + r.getStatus()));
                break;

            case COMPROMISED:
                // Exemple : déclencher une alerte (email, ticket, etc.)
                System.err.println("COMPROMIS — " + report.getInvalidLogs()
                        + " logs invalides sur " + report.getTotalLogsVerified()
                        + ". Escalade requise.");
                break;

            case ERROR:
                System.err.println("Erreur pendant l'audit — vérifier la connectivité BD.");
                break;
        }
    }
}
