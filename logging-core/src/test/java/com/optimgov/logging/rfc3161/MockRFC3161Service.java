package com.optimgov.logging.rfc3161;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * Service Mock RFC 3161 pour les tests unitaires.
 * Évite les appels réseau vers une TSA réelle (FreeTSA, DigiCert, etc.).
 */
public class MockRFC3161Service implements RFC3161Service {

    private static final Logger log = LoggerFactory.getLogger(MockRFC3161Service.class);
    private static final int HASH_PREVIEW_LENGTH = 8;

    @Override
    public String getTimestamp(String hash) throws RFC3161Exception {
        if (hash == null) {
            throw new RFC3161Exception("Hash ne peut pas être null");
        }

        // FIX : safePreview() au lieu de hash.substring(0, 8)
        log.info("✅ Mock TSA: timestamp obtenu pour hash: {}...", safePreview(hash));

        // Génère un faux token déterministe basé sur hash + timestamp
        long now = System.nanoTime();
        String payload = "MOCK_TSA|" + hash + "|" + now;

        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] tokenBytes = md.digest(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(tokenBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new RFC3161Exception("SHA-256 indisponible", e);
        }
    }

    @Override
    public boolean verifyTimestamp(String hash, String token) throws RFC3161Exception {
        // Validation défensive — retourne false sans exception
        if (hash == null || token == null || token.isEmpty()) {
            return false;
        }

        // Vérifier que le token est du Base64 valide
        try {
            Base64.getDecoder().decode(token);
        } catch (IllegalArgumentException e) {
            return false;
        }

        log.info("✅ Mock TSA: timestamp vérifié");
        return true;
    }

    /**
     * Retourne les N premiers caractères d'une chaîne sans risque d'IndexOutOfBoundsException.
     * Utilisé uniquement pour les logs.
     */
    private static String safePreview(String s) {
        if (s == null) return "null";
        return s.substring(0, Math.min(HASH_PREVIEW_LENGTH, s.length()));
    }
}
