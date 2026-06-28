package com.optimgov.logging.storage;

import com.optimgov.logging.model.LogEntry;
import java.util.List;
import java.util.Optional;

/**
 * Interface pour le stockage des logs.
 *
 *  Supporte:
 *  - PostgreSQL
 *  - MongoDB (futur)
 *
 */
public interface LogStorage {

    /**
     * Initialise le schéma de la BD.
     *
     * Crée les tables/collections si nécessaire.
     */
    void initializeSchema() throws Exception;

    /**
     * Sauvegarde une entrée de log.
     *
     * @param entry l'entrée à sauvegarder
     * @throws Exception si l'opération échoue
     */
    void save(LogEntry entry) throws Exception;

    /**
     * Mettre a jour la BD.
     * @param logId Id du log
     * @param token token du RFC 3161
     */
    void updateTimestampToken(String logId, String token);

    /**
     * Récupère une entrée par ID.
     *
     * @param id l'ID de l'entrée
     * @return l'entrée si trouvée
     * @throws Exception si l'opération échoue
     */
    Optional<LogEntry> findById(String id) throws Exception;

    /**
     * Récupère toutes les entrées.
     *
     * @return liste de toutes les entrées
     * @throws Exception si l'opération échoue
     */
    List<LogEntry> findAll() throws Exception;

    /**
     * Récupère les entrées pour une source donnée.
     *
     * @param source le composant source
     * @return liste des entrées
     * @throws Exception si l'opération échoue
     */
    List<LogEntry> findBySource(String source) throws Exception;

    /**
     * Compte le nombre d'entrées.
     *
     * @return le nombre total
     * @throws Exception si l'opération échoue
     */
    long count() throws Exception;
}
