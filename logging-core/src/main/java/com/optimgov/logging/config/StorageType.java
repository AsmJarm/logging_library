package com.optimgov.logging.config;

import lombok.Getter;

/**
 * Types de stockage supportés par la bibliothèque.
 */
@Getter
public enum StorageType {

    /** Stockage relationnel PostgreSQL - seul backend actuellement implémenté ({@link com.optimgov.logging.storage.PostgreSQLStorage}). */
    POSTGRESQL("PostgreSQL - Base de données relationnelle"),

    /** Stockage NoSQL documentaire MongoDB - prévu mais pas encore implémenté (lève {@link UnsupportedOperationException}). */
    MONGODB("MongoDB - Base de données NoSQL documentaire");

    /** Description lisible du type de stockage. */
    private final String description;

    StorageType(String description) {

        this.description = description;
    }

}