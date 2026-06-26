package com.optimgov.logging.crypto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires pour SHA256CryptoEngine.
 *
 * Vérifie que le hachage fonctionne correctement:
 * - Déterministe (même input = même hash)
 * - Correct (résultat connu pour inputs connus)
 * - Rapide (performance acceptable)
 */
class SHA256CryptoEngineTest {

    private CryptoEngine cryptoEngine;

    @BeforeEach
    void setUp() {
        cryptoEngine = new SHA256CryptoEngine();
    }

    // ============== TESTS DE HACHAGE ==============

    @Test
    void testHashReturnsCorrectLength() throws CryptoException {
        String input = "test";
        String hash = cryptoEngine.hash(input);

        assertEquals(64, hash.length(), "Le hash SHA-256 doit faire 64 caractères");
    }

    @Test
    void testHashIsDeterministic() throws CryptoException {
        String input = "test input";
        String hash1 = cryptoEngine.hash(input);
        String hash2 = cryptoEngine.hash(input);

        assertEquals(hash1, hash2, "Le hachage doit être déterministe");
    }

    @Test
    void testHashIsDifferentForDifferentInputs() throws CryptoException {
        String input1 = "test1";
        String input2 = "test2";
        String hash1 = cryptoEngine.hash(input1);
        String hash2 = cryptoEngine.hash(input2);

        assertNotEquals(hash1, hash2, "Entrées différentes = hashes différents");
    }

    @Test
    void testHashIsHexadecimal() throws CryptoException {
        String input = "test";
        String hash = cryptoEngine.hash(input);

        assertTrue(hash.matches("[0-9a-f]{64}"), "Le hash doit être en hexadécimal");
    }

    @Test
    void testHashEmptyString() throws CryptoException {
        String hash = cryptoEngine.hash("");
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", hash);
    }

    @Test
    void testHashSpecialCharacters() throws CryptoException {
        String input = "Asmae@123!#$%";
        String hash = cryptoEngine.hash(input);

        assertNotNull(hash);
        assertEquals(64, hash.length());
    }

    @Test
    void testHashUnicodeCharacters() throws CryptoException {
        String input = "Asmae جرموني مرحبا";
        String hash = cryptoEngine.hash(input);

        assertNotNull(hash);
        assertEquals(64, hash.length());
    }

    @Test
    void testHashNullInput() {
        assertThrows(IllegalArgumentException.class, () -> {
            cryptoEngine.hash(null);
        });
    }

    @Test
    void testHashPerformance() throws CryptoException {
        String input = "Lorem ipsum dolor sit amet, consectetur adipiscing elit.";

        long startTime = System.nanoTime();
        for (int i = 0; i < 1000; i++) {
            cryptoEngine.hash(input);
        }
        long endTime = System.nanoTime();

        long durationMs = (endTime - startTime) / 1_000_000;
        System.out.println("1000 hachages: " + durationMs + "ms");

        assertTrue(durationMs < 100, "Le hachage est trop lent: " + durationMs + "ms");
    }
}
