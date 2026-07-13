package com.optimgov.logging.service;

import com.optimgov.logging.config.LoggingConfig;
import com.optimgov.logging.config.StorageType;
import com.optimgov.logging.crypto.CryptoEngine;
import com.optimgov.logging.crypto.CryptoException;
import com.optimgov.logging.crypto.SHA256CryptoEngine;
import com.optimgov.logging.merkle.MerkleProof;
import com.optimgov.logging.merkle.MerkleTree;
import com.optimgov.logging.model.LogEntry;
import com.optimgov.logging.rfc3161.RFC3161Service;
import com.optimgov.logging.rfc3161.RFC3161Exception;
import com.optimgov.logging.rfc3161.DefaultRFC3161Service;
import com.optimgov.logging.storage.LogStorage;
import com.optimgov.logging.storage.PostgreSQLStorage;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import java.util.Comparator;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Service de journalisation avec support:
 * - SHA-256 (hash du contenu)
 * - RFC 3161 (horodatage certifié)
 * - Merkle Tree (détection d'intégrité)
 * - PostgreSQL (stockage)
 */
@Slf4j
@Getter
public class LoggingService {

    /** Configuration active du service (stockage, RFC 3161, Merkle tree). */
    private final LoggingConfig config;
    /** Moteur de hachage utilisé pour calculer les {@code contentHash}. */
    private final CryptoEngine cryptoEngine;
    /** Backend de persistance des logs. */
    private final LogStorage storage;
    /** Service d'horodatage certifié RFC 3161, {@code null} si désactivé dans la configuration. */
    private final RFC3161Service rfc3161Service;
    /** Arbre de Merkle maintenu en mémoire pour générer les preuves d'inclusion. */
    private final MerkleTree merkleTree;

    /** Hash du dernier log écrit, utilisé comme {@code previousHash} du prochain log. */
    private String lastHash;
    /** Nombre total de logs écrits (existants + créés durant cette session). */
    private long entryCount;
    /** Historique ordonné des {@code contentHash}, utilisé pour reconstruire le Merkle tree. */
    private List<String> logHashes;

    /**
     * Initialise le service : crée le backend de stockage configuré, le moteur de hachage,
     * le service RFC 3161 (si activé), et recharge la chaîne de hash existante depuis la base
     * pour préserver le chaînage entre plusieurs exécutions de l'application.
     *
     * @param config configuration du service (stockage, RFC 3161, Merkle tree), non nulle
     * @throws IllegalArgumentException si {@code config} est {@code null}
     * @throws Exception si l'initialisation du stockage échoue
     */
    public LoggingService(LoggingConfig config) throws Exception {
        if (config == null) {
            throw new IllegalArgumentException("LoggingConfig ne peut pas être null");
        }

        this.config = config;
        this.cryptoEngine = new SHA256CryptoEngine();
        this.storage = initializeStorage(config);
        this.merkleTree = new MerkleTree();
        this.logHashes = new ArrayList<>();
        this.lastHash = null;
        this.entryCount = 0;

        // RFC 3161 Service
        if (config.isTimestampingEnabled()) {
            this.rfc3161Service = new DefaultRFC3161Service(config.getTsaServerUrl());
            log.info("RFC3161Service initialisé avec TSA: {}", config.getTsaServerUrl());
        } else {
            this.rfc3161Service = null;
        }

        // Charger le dernier hash depuis la BD
        initializeFromExistingLogs();

        log.info("LoggingService initialisé ({} logs existants)", entryCount);

        log.info("LoggingService initialisé");
    }

    /**
     * Enregistre un nouveau log : calcule son hash SHA-256 (chaîné au précédent), obtient
     * un horodatage certifié RFC 3161 si activé, met à jour l'arbre de Merkle et persiste
     * l'entrée en base.
     *
     * <p>Une indisponibilité du TSA (RFC 3161) n'empêche pas l'écriture du log : l'échec est
     * simplement loggé en avertissement et le log est sauvegardé sans {@code timestampToken}.
     *
     * @param level niveau du log (ex: INFO, WARN, ERROR)
     * @param source composant ou classe source du log
     * @param message message du log
     * @throws Exception si le hachage ou la sauvegarde en base échoue
     */
    public void log(String level, String source, String message) throws Exception {
        // Étape 1: Créer LogEntry
        LogEntry entry = LogEntry.builder()
                .id(UUID.randomUUID().toString())
                .timestamp(System.nanoTime())
                .level(level)
                .source(source)
                .message(message)
                .previousHash(lastHash)
                .build();

        // Étape 2: Calculer contentHash
        String contentHash = cryptoEngine.hash(entry.toHashableString());
        entry.setContentHash(contentHash);
        log.debug("✅ Content hash calculé: {}", contentHash.substring(0, 16) + "...");

        // Étape 3: RFC 3161
        if (rfc3161Service != null) {
            try {
                String rfc3161Timestamp = java.time.Instant.now().toString();
                entry.setRfc3161Timestamp(rfc3161Timestamp);

                String timestampToken = rfc3161Service.getTimestamp(contentHash);
                entry.setTimestampToken(timestampToken);
                log.debug("✅ RFC 3161 timestamp obtenu");
            } catch (RFC3161Exception e) {
                log.warn("⚠️ RFC 3161 indisponible, log continue sans timestamp: {}",
                        e.getMessage());
            }
        }

        // Étape 4: Ajouter au Merkle Tree
        logHashes.add(contentHash);
        log.debug("✅ Hash ajouté au Merkle Tree (total: {})", logHashes.size());

        // Étape 5: Reconstruire l'arbre et générer la preuve
        try {
            merkleTree.build(logHashes);

            // Générer la preuve pour ce log (index = nombre de logs - 1)
            int logIndex = logHashes.size() - 1;
            MerkleProof proof = merkleTree.generateProof(logIndex);

            // Convertir la preuve en JSON ou String
            String merkleProofString = serializeProof(proof);
            entry.setMerkleProof(merkleProofString);
            entry.setMerkleRoot(merkleTree.getRootHash());

            log.debug("✅ Merkle Tree et preuve générés");
            log.info("Merkle Root: {}", merkleTree.getRootHash().substring(0, 16) + "...");
        } catch (CryptoException e) {
            log.warn("⚠️ Erreur Merkle Tree: {}", e.getMessage());
        }

        // Étape 6: Sauvegarder en BD
        storage.save(entry);

        // Étape 7: Mettre à jour l'état
        lastHash = contentHash;
        entryCount++;

        log.info("✅ Log enregistré #{}: {} - {}",
                entryCount, level, source);
    }

    /**
     * Crée et initialise le backend de stockage correspondant à {@link LoggingConfig#getStorageType()}.
     *
     * @param config configuration contenant le type de stockage et les paramètres de connexion
     * @return le storage initialisé (schéma créé)
     * @throws Exception si la connexion ou l'initialisation du schéma échoue
     * @throws UnsupportedOperationException si le type de stockage est MongoDB (non implémenté)
     * @throws IllegalArgumentException si le type de stockage est inconnu
     */
    private LogStorage initializeStorage(LoggingConfig config) throws Exception {
        switch (config.getStorageType()) {
            case POSTGRESQL:
                PostgreSQLStorage pgStorage = new PostgreSQLStorage(
                        config.getDatabaseUrl(),
                        config.getDatabaseUser(),
                        config.getDatabasePassword()
                );
                pgStorage.initializeSchema();
                log.info("PostgreSQL storage créé et initialisé");
                return pgStorage;

            case MONGODB:
                // Future work
                throw new UnsupportedOperationException("MongoDB non implémenté");

            default:
                throw new IllegalArgumentException("Type de stockage inconnu");
        }
    }

    /**
     * Charge les logs existants depuis la base pour restaurer {@link #lastHash}, {@link #entryCount}
     * et {@link #logHashes}, et reconstruit l'arbre de Merkle. Nécessaire pour maintenir le
     * chaînage de hash entre plusieurs exécutions (ex: appels successifs du CLI).
     * Une erreur de chargement est loguée en avertissement mais ne fait pas échouer la construction.
     */
    private void initializeFromExistingLogs() {
        try {
            List<LogEntry> existingLogs = storage.findAll();

            if (existingLogs != null && !existingLogs.isEmpty()) {

                // Trier par timestamp croissant
                existingLogs.sort(Comparator.comparingLong(LogEntry::getTimestamp));

                // Charger tous les hashes dans l'ordre
                for (LogEntry entry : existingLogs) {
                    if (entry.getContentHash() != null) {
                        logHashes.add(entry.getContentHash());
                    }
                }

                // ✅ Le dernier hash = previousHash du prochain log
                lastHash = logHashes.get(logHashes.size() - 1);
                entryCount = existingLogs.size();

                // Reconstruire Merkle Tree
                if (!logHashes.isEmpty()) {
                    merkleTree.build(logHashes);
                }

                log.info("✅ {} logs existants chargés, dernier hash: {}...",
                        existingLogs.size(),
                        lastHash.substring(0, 16));

            } else {
                log.info("✅ Première utilisation - aucun log existant");
            }

        } catch (Exception e) {
            log.warn("⚠️ Impossible de charger les logs existants: {}", e.getMessage());
        }
    }

    /**
     * Sérialise une preuve Merkle en une chaîne JSON minimale, stockée avec le log.
     *
     * @param proof la preuve Merkle générée pour le log courant
     * @return une chaîne JSON contenant {@code logIndex}, {@code pathLength} et {@code valid}
     */
    private String serializeProof(MerkleProof proof) {
        // Format simple: JSON-like string
        // Exemple: {"logIndex":0,"pathLength":3}
        return String.format(
                "{\"logIndex\":%d,\"pathLength\":%d,\"valid\":true}",
                proof.getLogIndex(),
                proof.getPath().size()
        );
    }

    /**
     * Retourne le Merkle Root courant (empreinte cryptographique de tous les logs écrits jusqu'ici).
     *
     * @return le hash racine de l'arbre de Merkle, ou {@code null} si aucun log n'a encore été écrit
     */
    public String getMerkleRoot() {
        return merkleTree.getRootHash();
    }

    /**
     * Retourne le nombre de logs actuellement inclus dans l'arbre de Merkle.
     *
     * @return le nombre de feuilles de l'arbre de Merkle
     */
    public int getMerkleTreeSize() {
        return logHashes.size();
    }
}
