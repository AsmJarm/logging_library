package com.optimgov.logging.rfc3161;

import lombok.extern.slf4j.Slf4j;
import java.util.Base64;

/**
 * Mock RFC 3161 Service pour les tests.
 *
 * Simule un vrai TSA sans faire d'appels réseau.
 * Utile pour les tests unitaires.
 */
@Slf4j
public class MockRFC3161Service implements RFC3161Service {

    /**
     * Simule un appel au TSA en retournant un token factice.
     */
    @Override
    public String getTimestamp(String contentHash) throws RFC3161Exception {
        // Créer un token factice en Base64
        String mockToken = "MOCK_RFC3161_TOKEN_" + contentHash + "_" + System.currentTimeMillis();
        String encodedToken = Base64.getEncoder().encodeToString(mockToken.getBytes());

        log.info("✅ Mock TSA: timestamp obtenu pour hash: {}",
                contentHash.substring(0, 8) + "...");

        return encodedToken;
    }

    /**
     * Vérifie qu'un token est valide (mock: toujours valide).
     */
    @Override
    public boolean verifyTimestamp(String contentHash, String timestampToken)
            throws RFC3161Exception {

        if (timestampToken == null || timestampToken.isEmpty()) {
            return false;
        }

        try {
            // Juste vérifier que c'est du Base64 valide
            Base64.getDecoder().decode(timestampToken);
            log.info("✅ Mock TSA: timestamp vérifié");
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
