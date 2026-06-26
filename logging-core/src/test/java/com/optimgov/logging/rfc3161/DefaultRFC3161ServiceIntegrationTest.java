package com.optimgov.logging.rfc3161;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests d'intégration pour RFC 3161 avec le vrai TSA.
 *
 * ⚠️ IMPORTANT:
 * - Utilise le vrai freetsa.org (réseau requis)
 * - Lent (> 1 seconde par test)
 * - À exécuter manuellement avant la production
 * - Pas exécuté automatiquement (tagged "integration")
 *
 * Exécuter:
 * mvn test -Dgroups="integration"
 */
@Tag("integration")
@DisplayName("RFC 3161 Integration Tests (Vrai TSA - sectigo.com)")
class DefaultRFC3161ServiceIntegrationTest {

    private RFC3161Service rfc3161Service;
    private static final String FREETSA_URL = "https://timestamp.sectigo.com";

    @BeforeEach
    void setUp() {
        // Utiliser le VRAI service (pas le mock!)
        rfc3161Service = new DefaultRFC3161Service(FREETSA_URL);

        System.out.println("\n🔗 Tests avec VRAI TSA: " + FREETSA_URL);
    }

    // ============================================================
    // TEST RÉEL: Appeler freetsa.org et obtenir un token
    // ============================================================

    @Test
    @DisplayName("Integration: Obtenir un timestamp du vrai TSA (freetsa.org)")
    void testGetTimestampFromRealTSA() throws RFC3161Exception {
        String contentHash = "a7f3e2d1c9b4f8e2a1b3c5d7e9f0a1b2c3d4e5f6a7b8c9d0e1f2a3b4c5d6e745";

        System.out.println("\n=== TEST RÉEL: Appel Sectigo TSA ===");
        System.out.println("Hash: " + contentHash);
        System.out.println("Attente de réponse du TSA...");

        // Appeler le VRAI TSA
        long startTime = System.currentTimeMillis();
        String timestampToken = rfc3161Service.getTimestamp(contentHash);
        long duration = System.currentTimeMillis() - startTime;

        // Vérifications
        assertNotNull(timestampToken, "Token ne doit pas être null");
        assertFalse(timestampToken.isEmpty(), "Token ne doit pas être vide");
        assertTrue(timestampToken.length() > 0, "Token doit avoir une longueur > 0");

        System.out.println("✅ Token reçu du TSA réel!");
        System.out.println("   Token: " + timestampToken.substring(0, 50) + "...");
        System.out.println("   Longueur: " + timestampToken.length() + " chars");
        System.out.println("   Temps: " + duration + " ms");
    }

    @Test
    @DisplayName("Integration: Vérifier le token du vrai TSA")
    void testVerifyTimestampFromRealTSA() throws RFC3161Exception {
        String contentHash = "3f8a2c7e9b1d4f6a8c0e2b5d7f9a1c3e6b8d0f2a4c7e9b1d5f8a0c2e4b6d9f1a";

        System.out.println("\n=== TEST RÉEL: Vérifier token TSA ===");

        // Obtenir le token du vrai TSA
        String timestampToken = rfc3161Service.getTimestamp(contentHash);

        System.out.println("Token obtenu, vérification...");

        // Vérifier le token
        boolean isValid = rfc3161Service.verifyTimestamp(contentHash, timestampToken);

        assertTrue(isValid, "Token du vrai TSA doit être valide");

        System.out.println("✅ Token du vrai TSA est valide!");
    }

    @Test
    @DisplayName("Integration: Plusieurs hashes successifs")
    void testMultipleTimestampsFromRealTSA() throws RFC3161Exception, InterruptedException {
        // ↑ Ajoute InterruptedException à throws

        System.out.println("\n=== TEST RÉEL: Plusieurs timestamps ===");

        String[] hashes = {
                "1111111111111111111111111111111111111111111111111111111111111111",
                "2222222222222222222222222222222222222222222222222222222222222222",
                "3333333333333333333333333333333333333333333333333333333333333333"
        };

        for (int i = 0; i < hashes.length; i++) {
            String hash = hashes[i];
            System.out.println("\n" + (i+1) + ". Envoi hash: " + hash.substring(0, 16) + "...");

            long startTime = System.currentTimeMillis();
            String token = rfc3161Service.getTimestamp(hash);
            long duration = System.currentTimeMillis() - startTime;

            assertNotNull(token, "Token ne doit pas être null");
            System.out.println("   ✅ Token reçu en " + duration + " ms");

            // Petit délai entre les requêtes (respecter le serveur TSA)
            if (i < hashes.length - 1) {
                Thread.sleep(1000);  // ← Maintenant OK!
            }
        }
    }
}
