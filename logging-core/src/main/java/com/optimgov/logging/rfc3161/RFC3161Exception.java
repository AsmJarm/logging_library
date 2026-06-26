package com.optimgov.logging.rfc3161;

/**
 * Exception levée lors d'une erreur RFC 3161 (TSA).
 */
public class RFC3161Exception extends Exception {

    public RFC3161Exception(String message) {
        super(message);
    }

    public RFC3161Exception(String message, Throwable cause) {
        super(message, cause);
    }
}
