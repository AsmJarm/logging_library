package com.optimgov.logging.rfc3161;

/**
 * Exception levée lors d'une erreur RFC 3161 (TSA).
 */
public class RFC3161Exception extends Exception {

    /**
     * Crée une exception RFC 3161 avec un message.
     *
     * @param message description de l'erreur
     */
    public RFC3161Exception(String message) {
        super(message);
    }

    /**
     * Crée une exception RFC 3161 avec un message et une cause sous-jacente.
     *
     * @param message description de l'erreur
     * @param cause exception d'origine ayant causé l'échec (ex: erreur réseau, TSA)
     */
    public RFC3161Exception(String message, Throwable cause) {
        super(message, cause);
    }
}
