package com.optimgov.logging.storage;

import com.optimgov.logging.model.LogEntry;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implémentation PostgreSQL de LogStorage.
 *
 * Utilise HikariCP pour connection pooling.
 *
 * Exemple:
 * <pre>
 *   PostgreSQLStorage storage = new PostgreSQLStorage(
 *       "jdbc:postgresql://localhost:5432/logs",
 *       "logs_user",
 *       "password"
 *   );
 *
 *   LogEntry entry = LogEntry.builder()
 *       .id("550e8400-e29b-41d4-a716-446655440000")
 *       .timestamp(System.nanoTime())
 *       .level("INFO")
 *       .source("com.example.auth")
 *       .message("User login")
 *       .contentHash("a7f3e2d1...")
 *       .build();
 *
 *   storage.save(entry);
 * </pre>
 */
@Slf4j
public class PostgreSQLStorage implements LogStorage {

    private final HikariDataSource dataSource;

    /**
     * Crée une connexion PostgreSQL avec HikariCP.
     *
     * @param url URL de connexion (jdbc:postgresql://host:port/database)
     * @param user Utilisateur
     * @param password Mot de passe
     * @throws SQLException Si la connexion échoue
     */
    public PostgreSQLStorage(String url, String user, String password) throws SQLException {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(user);
        config.setPassword(password);
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(30000);
        config.setIdleTimeout(600000);
        config.setMaxLifetime(1800000);

        this.dataSource = new HikariDataSource(config);
        log.info("PostgreSQL storage initialisé: {}", url);
    }

    /**
     * Initialise le schema si nécessaire.
     *
     * @throws SQLException Si l'opération échoue
     */
    public void initializeSchema() throws SQLException {
        String schema = """
            CREATE TABLE IF NOT EXISTS log_entries (
                id VARCHAR(36) PRIMARY KEY,
                timestamp BIGINT NOT NULL,
                rfc3161_timestamp VARCHAR(50),
                timestamp_token TEXT,
                level VARCHAR(20) NOT NULL,
                source VARCHAR(255) NOT NULL,
                message TEXT NOT NULL,
                previous_hash VARCHAR(64),
                content_hash VARCHAR(64) NOT NULL UNIQUE,
                merkle_root VARCHAR(64),
                merkle_proof TEXT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            );
            
            CREATE INDEX IF NOT EXISTS idx_source ON log_entries(source);
            CREATE INDEX IF NOT EXISTS idx_level ON log_entries(level);
            CREATE INDEX IF NOT EXISTS idx_timestamp ON log_entries(timestamp);
            CREATE INDEX IF NOT EXISTS idx_content_hash ON log_entries(content_hash);
            """;

        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(schema);
            log.info("Schema PostgreSQL initialisé");
        } catch (SQLException e) {
            log.error("Erreur lors de l'initialisation du schema", e);
            throw e;
        }
    }

    /**
     * Sauvegarde une entrée de log.
     *
     * @param entry l'entrée à sauvegarder
     * @throws Exception si l'opération échoue
     */
    @Override
    public void save(LogEntry entry) throws Exception {
        String sql = """
            INSERT INTO log_entries (
                id, timestamp, rfc3161_timestamp, timestamp_token,
                level, source, message,
                previous_hash, content_hash,
                merkle_root, merkle_proof
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, entry.getId());
            pstmt.setLong(2, entry.getTimestamp());
            pstmt.setString(3, entry.getRfc3161Timestamp());
            pstmt.setString(4, entry.getTimestampToken());
            pstmt.setString(5, entry.getLevel());
            pstmt.setString(6, entry.getSource());
            pstmt.setString(7, entry.getMessage());
            pstmt.setString(8, entry.getPreviousHash());
            pstmt.setString(9, entry.getContentHash());
            pstmt.setString(10, entry.getMerkleRoot());
            pstmt.setString(11, entry.getMerkleProof());

            int rowsInserted = pstmt.executeUpdate();
            if (rowsInserted > 0) {
                log.debug("Log entry sauvegardé: {}", entry.getId());
            } else {
                throw new Exception("Insertion failed");
            }
        } catch (SQLException e) {
            log.error("Erreur lors de la sauvegarde du log", e);
            throw e;
        }
    }

    /**
     *
     * @param logId Id du log
     * @param token token du RFC 3161
     */
    public void updateTimestampToken(String logId, String token) {
        String sql = "UPDATE log_entries SET timestamp_token = ? WHERE id = ?";
        try (var conn = dataSource.getConnection();
             var stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, token);
            stmt.setString(2, logId);
            stmt.executeUpdate();
            log.debug("✅ Token RFC3161 mis à jour pour log {}", logId);
        } catch (Exception e) {
            log.warn("⚠️ Impossible de mettre à jour le token: {}", e.getMessage());
        }
    }

    /**
     * Récupère une entrée par ID.
     *
     * @param id l'ID de l'entrée
     * @return l'entrée si trouvée
     * @throws Exception si l'opération échoue
     */
    @Override
    public Optional<LogEntry> findById(String id) throws Exception {
        String sql = "SELECT * FROM log_entries WHERE id = ?";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, id);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                LogEntry entry = mapRowToLogEntry(rs);
                log.debug("Log entry trouvé: {}", id);
                return Optional.of(entry);
            }
            return Optional.empty();
        } catch (SQLException e) {
            log.error("Erreur lors de la recherche du log", e);
            throw e;
        }
    }

    /**
     * Récupère toutes les entrées.
     *
     * @return liste de toutes les entrées
     * @throws Exception si l'opération échoue
     */
    @Override
    public List<LogEntry> findAll() throws Exception {
        String sql = "SELECT * FROM log_entries ORDER BY timestamp ASC";
        List<LogEntry> entries = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                entries.add(mapRowToLogEntry(rs));
            }
            log.debug("Récupéré {} log entries", entries.size());
            return entries;
        } catch (SQLException e) {
            log.error("Erreur lors de la récupération de tous les logs", e);
            throw e;
        }
    }

    /**
     * Récupère les entrées pour une source donnée.
     *
     * @param source le composant source
     * @return liste des entrées
     * @throws Exception si l'opération échoue
     */
    @Override
    public List<LogEntry> findBySource(String source) throws Exception {
        String sql = "SELECT * FROM log_entries WHERE source = ? ORDER BY timestamp ASC";
        List<LogEntry> entries = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, source);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                entries.add(mapRowToLogEntry(rs));
            }
            log.debug("Récupéré {} log entries pour source: {}", entries.size(), source);
            return entries;
        } catch (SQLException e) {
            log.error("Erreur lors de la récupération des logs par source", e);
            throw e;
        }
    }

    /**
     * Compte le nombre d'entrées.
     *
     * @return le nombre total
     * @throws Exception si l'opération échoue
     */
    @Override
    public long count() throws Exception {
        String sql = "SELECT COUNT(*) FROM log_entries";

        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            if (rs.next()) {
                long count = rs.getLong(1);
                log.debug("Nombre total de logs: {}", count);
                return count;
            }
            return 0;
        } catch (SQLException e) {
            log.error("Erreur lors du comptage des logs", e);
            throw e;
        }
    }

    /**
     * Mappe une ligne ResultSet à un LogEntry.
     */
    private LogEntry mapRowToLogEntry(ResultSet rs) throws SQLException {
        return LogEntry.builder()
                .id(rs.getString("id"))
                .timestamp(rs.getLong("timestamp"))
                .rfc3161Timestamp(rs.getString("rfc3161_timestamp"))
                .timestampToken(rs.getString("timestamp_token"))
                .level(rs.getString("level"))
                .source(rs.getString("source"))
                .message(rs.getString("message"))
                .previousHash(rs.getString("previous_hash"))
                .contentHash(rs.getString("content_hash"))
                .merkleRoot(rs.getString("merkle_root"))
                .merkleProof(rs.getString("merkle_proof"))
                .build();
    }

    /**
     * Ferme les ressources (important!).
     */
    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            log.info("PostgreSQL storage fermé");
        }
    }
}
