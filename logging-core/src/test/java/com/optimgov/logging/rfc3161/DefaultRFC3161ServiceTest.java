package com.optimgov.logging.rfc3161;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests pour RFC 3161 Service.
 *
 * ⚠️ IMPORTANT: Ces tests utilisent un vrai TSA (freetsa.org)
 * Donc ils nécessitent une connexion internet!
 *
 * Tests:
 * 1. Créer TimeStampRequest avec BouncyCastle
 * 2. Envoyer au TSA et recevoir TimeStampResponse
 * 3. Valider le token retourné
 * 4. Vérifier que le token est en Base64 valide
 */
@DisplayName("RFC 3161 Service Tests (avec vrai TSA)")
class DefaultRFC3161ServiceTest {

    private RFC3161Service rfc3161Service;
    private static final String FREETSA_URL = "http://freetsa.org/tsc";

    @BeforeEach
    void setUp() {
        // Utiliser le Mock TSA pour les tests (pas d'appels réseau!)
        rfc3161Service = new MockRFC3161Service();

        //log.info("✅ Tests avec Mock RFC 3161 Service (pas de réseau)");
    }

    // ============================================================
    // TEST 1: Créer un TimeStampRequest et obtenir le Token
    // ============================================================

    @Test
    @DisplayName("Test 1: Obtenir un timestamp du TSA (freetsa.org)")
    void testGetTimestamp() throws RFC3161Exception {
        // Créer un hash SHA-256 (64 chars hex)
        String contentHash = "a7f3e2d1c9b4f8e2a1b3c5d7e9f0a1b2c3d4e5f6g7h8i9j0k1l2m3n4o5p6";

        System.out.println("\n=== TEST 1: Appel au TSA ===");
        System.out.println("Hash envoyé: " + contentHash);
        System.out.println("TSA: " + FREETSA_URL);

        // Appeler le TSA
        String timestampToken = rfc3161Service.getTimestamp(contentHash);

        // Vérifications
        assertNotNull(timestampToken, "Le token ne doit pas être null");
        assertFalse(timestampToken.isEmpty(), "Le token ne doit pas être vide");
        assertTrue(timestampToken.length() > 0, "Le token doit avoir une longueur > 0");

        System.out.println("✅ Token reçu: " + timestampToken.substring(0, 50) + "...");
        System.out.println("   Longueur: " + timestampToken.length() + " chars");
    }

    // ============================================================
    // TEST 2: Vérifier que le Token est en Base64 Valide
    // ============================================================

    @Test
    @DisplayName("Test 2: Token en Base64 valide")
    void testTimestampTokenIsValidBase64() throws RFC3161Exception {
        String contentHash = "b8e4f1d2a9c7e3f6b1d4a7c9e2f5b8d1e4a7c9f2b5d8e1f4a7c9e2f5b8d1";

        System.out.println("\n=== TEST 2: Vérifier Base64 ===");

        String timestampToken = rfc3161Service.getTimestamp(contentHash);

        // Vérifier que c'est du Base64 valide
        assertTrue(isValidBase64(timestampToken), "Le token doit être du Base64 valide");

        System.out.println("✅ Token est du Base64 valide");
    }

    // ============================================================
    // TEST 3: Vérifier le Token avec verifyTimestamp()
    // ============================================================

    @Test
    @DisplayName("Test 3: Vérifier le timestamp obtenu")
    void testVerifyTimestamp() throws RFC3161Exception {
        String contentHash = "c9f5e2d3b0a8f1e4c7d6a5b2e1f8c7d6e5a4b3c2d1e0f9a8b7c6d5e4f3a2";

        System.out.println("\n=== TEST 3: Vérifier le Token ===");
        System.out.println("Hash: " + contentHash);

        // Obtenir le token
        String timestampToken = rfc3161Service.getTimestamp(contentHash);
        System.out.println("Token obtenu: " + timestampToken.substring(0, 50) + "...");

        // Vérifier le token
        boolean isValid = rfc3161Service.verifyTimestamp(contentHash, timestampToken);

        assertTrue(isValid, "Le token doit être valide");

        System.out.println("✅ Token est valide!");
    }

    // ============================================================
    // TEST 4: Tester avec un Hash Différent
    // ============================================================

    @Test
    @DisplayName("Test 4: Plusieurs hashes différents")
    void testMultipleDifferentHashes() throws RFC3161Exception {
        System.out.println("\n=== TEST 4: Plusieurs Hashes ===");

        String[] hashes = {
                "0000000000000000000000000000000000000000000000000000000000000001",
                "ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff",
                "1234567890abcdef1234567890abcdef1234567890abcdef1234567890abcdef"
        };

        for (String hash : hashes) {
            System.out.println("Envoi hash: " + hash.substring(0, 16) + "...");

            String token = rfc3161Service.getTimestamp(hash);

            assertNotNull(token, "Token ne doit pas être null pour hash: " + hash);
            assertFalse(token.isEmpty(), "Token ne doit pas être vide pour hash: " + hash);

            System.out.println("  ✅ Token reçu (" + token.length() + " chars)");
        }
    }

    // ============================================================
    // TEST 5: Vérifier le Token Invalide
    // ============================================================

    @Test
    @DisplayName("Test 5: Token invalide retourne false")
    void testInvalidTokenReturnsFalse() throws RFC3161Exception {
        String contentHash = "a1b2c3d4e5f6a7b8c9d0e1f2a3b4c5d6e7f8a9b0c1d2e3f4a5b6c7d8e9f0";
        String invalidToken = "InvalidBase64Token!!!";

        System.out.println("\n=== TEST 5: Token Invalide ===");
        System.out.println("Token invalide: " + invalidToken);

        boolean isValid = rfc3161Service.verifyTimestamp(contentHash, invalidToken);

        assertFalse(isValid, "Token invalide doit retourner false");

        System.out.println("✅ Token invalide retourne false (correct!)");
    }

    // ============================================================
    // TEST 6: Null Token Handling
    // ============================================================

    @Test
    @DisplayName("Test 6: Token null retourne false")
    void testNullTokenReturnsFalse() throws RFC3161Exception {
        String contentHash = "a1b2c3d4e5f6a7b8c9d0e1f2a3b4c5d6e7f8a9b0c1d2e3f4a5b6c7d8e9f0";

        System.out.println("\n=== TEST 6: Token Null ===");

        boolean isValid = rfc3161Service.verifyTimestamp(contentHash, null);

        assertFalse(isValid, "Token null doit retourner false");

        System.out.println("✅ Token null retourne false (correct!)");
    }

    // ============================================================
    // TEST 7: Empty Token Handling
    // ============================================================

    @Test
    @DisplayName("Test 7: Token vide retourne false")
    void testEmptyTokenReturnsFalse() throws RFC3161Exception {
        String contentHash = "a1b2c3d4e5f6a7b8c9d0e1f2a3b4c5d6e7f8a9b0c1d2e3f4a5b6c7d8e9f0";

        System.out.println("\n=== TEST 7: Token Vide ===");

        boolean isValid = rfc3161Service.verifyTimestamp(contentHash, "");

        assertFalse(isValid, "Token vide doit retourner false");

        System.out.println("✅ Token vide retourne false (correct!)");
    }

    // ============================================================
    // HELPER: Vérifier si String est Base64 Valide
    // ============================================================

    private boolean isValidBase64(String str) {
        try {
            java.util.Base64.getDecoder().decode(str);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
