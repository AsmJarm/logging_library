package com.optimgov.logging.rfc3161;

import org.junit.jupiter.api.*;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Default RFC 3161 Service (Real) Tests")
class DefaultRFC3161ServiceRealTest {

    private DefaultRFC3161Service service;
    private static final String TSA_URL = "https://timestamp.sectigo.com";
    private static final String VALID_HASH =
            "a3f8c7d2e1b5f0c9d4a6e2b8f1c3d7e9a2b4c6d8e1f3a5b7c9d2e4f6a8b1c3d5";

    @BeforeEach
    void setUp() {
        service = new DefaultRFC3161Service(TSA_URL);
    }

    @Test
    @DisplayName("Constructeur avec URL valide ne doit pas lever d'exception")
    void constructor_withValidUrl_shouldNotThrow() {
        assertDoesNotThrow(() -> new DefaultRFC3161Service(TSA_URL));
    }

    @Test
    @DisplayName("Constructeur avec URL null doit lever une exception")
    void constructor_withNullUrl_shouldThrow() {
        assertThrows(Exception.class, () -> new DefaultRFC3161Service(null));
    }

    @Test
    @DisplayName("Constructeur avec URL vide doit lever une exception")
    void constructor_withEmptyUrl_shouldThrow() {
        assertThrows(Exception.class, () -> new DefaultRFC3161Service(""));
    }

    @Test
    @DisplayName("getTimestamp avec hash null doit lever RFC3161Exception")
    void getTimestamp_withNullHash_shouldThrowException() {
        assertThrows(RFC3161Exception.class, () -> service.getTimestamp(null));
    }

    @Test
    @DisplayName("getTimestamp avec hash de longueur impaire doit lever une exception")
    void getTimestamp_withOddLengthHash_shouldThrow() {
        assertThrows(RFC3161Exception.class, () -> service.getTimestamp("abc"));
    }

//    @Test
//    @DisplayName("getTimestamp avec hash contenant caractères invalides doit lever une exception")
//    void getTimestamp_withInvalidHexHash_shouldThrow() {
//        String invalidHash = "gggggggggggggggggggggggggggggggggggggggggggggggggggggggggggggggg";
//        assertThrows(RFC3161Exception.class, () -> service.getTimestamp(invalidHash));
//    }

    @Test
    @DisplayName("verifyTimestamp avec token null doit retourner false")
    void verifyTimestamp_withNullToken_shouldReturnFalse() throws RFC3161Exception {
        assertFalse(service.verifyTimestamp(VALID_HASH, null));
    }

    @Test
    @DisplayName("verifyTimestamp avec token vide doit retourner false")
    void verifyTimestamp_withEmptyToken_shouldReturnFalse() throws RFC3161Exception {
        assertFalse(service.verifyTimestamp(VALID_HASH, ""));
    }

    @Test
    @DisplayName("verifyTimestamp avec token invalide doit retourner false")
    void verifyTimestamp_withInvalidToken_shouldReturnFalse() throws RFC3161Exception {
        assertFalse(service.verifyTimestamp(VALID_HASH, "InvalidBase64!!!"));
    }

    @Test
    @DisplayName("getTimestamp avec hash valide et TSA disponible doit retourner un token")
    void getTimestamp_withValidHashAndAvailableTsa_shouldReturnToken() {
        try {
            String token = service.getTimestamp(VALID_HASH);
            assertNotNull(token, "Le token ne doit pas être null");
            assertFalse(token.isEmpty(), "Le token ne doit pas être vide");
            System.out.println("✅ TSA disponible - Token reçu (" + token.length() + " chars)");
        } catch (RFC3161Exception e) {
            // TSA indisponible ou pas de connexion réseau - on ignore
            System.out.println("⚠️  TSA indisponible : " + e.getMessage());
            assumeTrue(false, "TSA indisponible - test ignoré");
        }
    }

    private void assumeTrue(boolean condition, String message) {
        org.junit.jupiter.api.Assumptions.assumeTrue(condition, message);
    }
}
