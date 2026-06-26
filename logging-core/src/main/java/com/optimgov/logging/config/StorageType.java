package com.optimgov.logging.config;

import lombok.Getter;

/**
 * Types de stockage supportés par la bibliothèque.
 */
@Getter
public enum StorageType {
    POSTGRESQL("PostgreSQL - Base de données relationnelle"),
    MONGODB("MongoDB - Base de données NoSQL documentaire");

    private final String description;

    StorageType(String description) {

        this.description = description;
    }

}