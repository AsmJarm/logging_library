package com.optimgov.logging.crypto;

/**
 * Exception levée lors d'une erreur cryptographique.
 */
public class CryptoException extends Exception {

    public CryptoException(String message) {
        super(message);
    }

    public CryptoException(String message, Throwable cause) {
        super(message, cause);
    }
}