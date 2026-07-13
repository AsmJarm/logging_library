package com.optimgov.logging.config;

import lombok.Getter;

/**
 * Configuration pour la bibliothèque de logging.
 *
 * L'application qui utilise la bibliothèque crée cette configuration
 * et la passe à LoggingService.
 *
 * Exemple:
 * <pre>
 *   LoggingConfig config = LoggingConfig.builder()
 *     .storageType(StorageType.POSTGRESQL)
 *     .databaseUrl("jdbc:postgresql://localhost:5432/logs")
 *     .databaseUser("logs_user")
 *     .databasePassword("password")
 *     .build();
 *
 *   LoggingService logging = new LoggingService(config);
 *   logging.log("INFO", "com.example.app", "User login successful");
 * </pre>
 */
public class LoggingConfig {

    /**
     * -- GETTER --
     *
     * @return le type de backend de stockage configuré (PostgreSQL ou MongoDB)
     */
    // ============ STOCKAGE ============
    @Getter
    private final StorageType storageType;
    /**
     * -- GETTER --
     *
     * @return l'URL JDBC de la base de données (ex: {@code jdbc:postgresql://localhost:5432/audit_db})
     */
    @Getter
    private final String databaseUrl;
    /**
     * -- GETTER --
     *
     * @return l'utilisateur de connexion à la base de données
     */
    @Getter
    private final String databaseUser;
    /**
     * -- GETTER --
     *
     * @return le mot de passe de connexion à la base de données
     */
    @Getter
    private final String databasePassword;

    // ============ HORODATAGE RFC 3161 ============
    private final boolean enableTimestamping;
    /**
     * -- GETTER --
     *
     * @return l'URL du serveur TSA (Time Stamp Authority) utilisé pour RFC 3161
     */
    @Getter
    private final String tsaServerUrl;

    // ============ MERKLE TREE ============
    private final boolean enableMerkleTree;

    /**
     * Construit une configuration à partir d'un {@link Builder}.
     * Utiliser {@link #builder()} plutôt que d'appeler ce constructeur directement.
     *
     * @param builder le builder rempli avec les valeurs de configuration
     */
    public LoggingConfig(Builder builder) {
        this.storageType = builder.storageType;
        this.databaseUrl = builder.databaseUrl;
        this.databaseUser = builder.databaseUser;
        this.databasePassword = builder.databasePassword;
        this.enableTimestamping = builder.enableTimestamping;
        this.tsaServerUrl = builder.tsaServerUrl;
        this.enableMerkleTree = builder.enableMerkleTree;
    }

    /**
     * Indique si l'horodatage RFC 3161 est effectivement activé.
     * Nécessite à la fois {@code enableTimestamping = true} et une {@code tsaServerUrl} non nulle.
     *
     * @return true si l'horodatage certifié doit être utilisé
     */
    public boolean isTimestampingEnabled() {
        return enableTimestamping && tsaServerUrl != null;
    }

    /**
     * @return true si la génération de preuves Merkle est activée
     */
    public boolean isMerkleTreeEnabled() {
        return enableMerkleTree;
    }

    // ============ BUILDER ============

    /**
     * Crée un nouveau {@link Builder} pour construire une {@link LoggingConfig}.
     *
     * @return un builder avec les valeurs par défaut (storage PostgreSQL, timestamping désactivé)
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builder pour {@link LoggingConfig}.
     * Valide les champs obligatoires ({@code databaseUrl}, {@code databasePassword}) à l'appel de {@link #build()}.
     */
    public static class Builder {
        private StorageType storageType = StorageType.POSTGRESQL;
        private String databaseUrl;
        private String databaseUser = "logs_user";
        private String databasePassword;
        private boolean enableTimestamping = false;
        private String tsaServerUrl;
        private boolean enableMerkleTree = false;

        /**
         * Définit le backend de stockage (défaut: {@link StorageType#POSTGRESQL}).
         *
         * @param storageType le type de stockage
         * @return ce builder, pour chaînage
         */
        public Builder storageType(StorageType storageType) {
            this.storageType = storageType;
            return this;
        }

        /**
         * Définit l'URL JDBC de la base de données. Champ obligatoire.
         *
         * @param url URL de connexion (ex: {@code jdbc:postgresql://localhost:5432/audit_db})
         * @return ce builder, pour chaînage
         */
        public Builder databaseUrl(String url) {
            this.databaseUrl = url;
            return this;
        }

        /**
         * Définit l'utilisateur de connexion à la base de données (défaut: {@code "logs_user"}).
         *
         * @param user nom d'utilisateur
         * @return ce builder, pour chaînage
         */
        public Builder databaseUser(String user) {
            this.databaseUser = user;
            return this;
        }

        /**
         * Définit le mot de passe de connexion à la base de données. Champ obligatoire.
         *
         * @param password mot de passe
         * @return ce builder, pour chaînage
         */
        public Builder databasePassword(String password) {
            this.databasePassword = password;
            return this;
        }

        /**
         * Active ou désactive l'horodatage certifié RFC 3161 (défaut: désactivé).
         * Nécessite aussi {@link #tsaServerUrl(String)} pour être effectif.
         *
         * @param enable true pour activer l'horodatage
         * @return ce builder, pour chaînage
         */
        public Builder enableTimestamping(boolean enable) {
            this.enableTimestamping = enable;
            return this;
        }

        /**
         * Définit l'URL du serveur TSA (Time Stamp Authority) à contacter pour RFC 3161.
         *
         * @param url URL du TSA (ex: {@code https://timestamp.sectigo.com})
         * @return ce builder, pour chaînage
         */
        public Builder tsaServerUrl(String url) {
            this.tsaServerUrl = url;
            return this;
        }

        /**
         * Active ou désactive la génération de preuves Merkle (défaut: désactivé).
         *
         * @param enable true pour activer le Merkle tree
         * @return ce builder, pour chaînage
         */
        public Builder enableMerkleTree(boolean enable) {
            this.enableMerkleTree = enable;
            return this;
        }

        /**
         * Construit la {@link LoggingConfig} finale.
         *
         * @return la configuration validée
         * @throws IllegalArgumentException si {@code databaseUrl} ou {@code databasePassword} est manquant
         */
        public LoggingConfig build() {
            if (databaseUrl == null) {
                throw new IllegalArgumentException("databaseUrl est requis");
            }
            if (databasePassword == null) {
                throw new IllegalArgumentException("databasePassword est requis");
            }
            return new LoggingConfig(this);
        }
    }
}