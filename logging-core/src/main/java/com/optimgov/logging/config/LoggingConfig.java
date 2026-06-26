package com.optimgov.logging.config;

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

    // ============ STOCKAGE ============
    private final StorageType storageType;
    private final String databaseUrl;
    private final String databaseUser;
    private final String databasePassword;

    // ============ HORODATAGE RFC 3161 ============
    private final boolean enableTimestamping;
    private final String tsaServerUrl;

    // ============ MERKLE TREE ============
    private final boolean enableMerkleTree;

    public LoggingConfig(Builder builder) {
        this.storageType = builder.storageType;
        this.databaseUrl = builder.databaseUrl;
        this.databaseUser = builder.databaseUser;
        this.databasePassword = builder.databasePassword;
        this.enableTimestamping = builder.enableTimestamping;
        this.tsaServerUrl = builder.tsaServerUrl;
        this.enableMerkleTree = builder.enableMerkleTree;
    }

    // ============ GETTERS ============

    public StorageType getStorageType() {
        return storageType;
    }

    public String getDatabaseUrl() {return databaseUrl;}

    public String getDatabaseUser() {
        return databaseUser;
    }

    public String getDatabasePassword() {
        return databasePassword;
    }

    public boolean isTimestampingEnabled() {
        return enableTimestamping && tsaServerUrl != null;
    }

    public String getTsaServerUrl() {
        return tsaServerUrl;
    }

    public boolean isMerkleTreeEnabled() {
        return enableMerkleTree;
    }

    // ============ BUILDER ============

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private StorageType storageType = StorageType.POSTGRESQL;
        private String databaseUrl;
        private String databaseUser = "logs_user";
        private String databasePassword;
        private boolean enableTimestamping = false;
        private String tsaServerUrl;
        private boolean enableMerkleTree = false;

        public Builder storageType(StorageType storageType) {
            this.storageType = storageType;
            return this;
        }

        public Builder databaseUrl(String url) {
            this.databaseUrl = url;
            return this;
        }

        public Builder databaseUser(String user) {
            this.databaseUser = user;
            return this;
        }

        public Builder databasePassword(String password) {
            this.databasePassword = password;
            return this;
        }

        public Builder enableTimestamping(boolean enable) {
            this.enableTimestamping = enable;
            return this;
        }

        public Builder tsaServerUrl(String url) {
            this.tsaServerUrl = url;
            return this;
        }

        public Builder enableMerkleTree(boolean enable) {
            this.enableMerkleTree = enable;
            return this;
        }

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