package com.optimgov.logging.crypto;

/**
 * Exception levée lors d'une erreur cryptographique.
 */
public class CryptoException extends Exception {

    /**
     * Crée une exception cryptographique avec un message.
     *
     * @param message description de l'erreur
     */
    public CryptoException(String message) {
        super(message);
    }

    /**
     * Crée une exception cryptographique avec un message et une cause sous-jacente.
     *
     * @param message description de l'erreur
     * @param cause exception d'origine ayant causé l'échec
     */
    public CryptoException(String message, Throwable cause) {
        super(message, cause);
    }
}