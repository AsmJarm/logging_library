package com.optimgov.logging.audit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VerificationResultTest {

    @Test
    void isValid_statutValideHashesEgauxEtMerkleValide_retourneTrue() {
        VerificationResult result = VerificationResult.builder()
                .status(VerificationResult.VerificationStatus.VALID)
                .storedHash("abc123")
                .calculatedHash("abc123")
                .merkleProofValid(true)
                .build();

        assertTrue(result.isValid());
    }

    @Test
    void isValid_statutDifferentDeValid_retourneFalse() {
        VerificationResult result = VerificationResult.builder()
                .status(VerificationResult.VerificationStatus.HASH_MISMATCH)
                .storedHash("abc123")
                .calculatedHash("abc123")
                .merkleProofValid(true)
                .build();

        assertFalse(result.isValid());
    }

    @Test
    void isValid_hashesDifferents_retourneFalse() {
        VerificationResult result = VerificationResult.builder()
                .status(VerificationResult.VerificationStatus.VALID)
                .storedHash("abc123")
                .calculatedHash("xyz789")
                .merkleProofValid(true)
                .build();

        assertFalse(result.isValid());
    }

    @Test
    void isValid_merkleProofInvalide_retourneFalse() {
        VerificationResult result = VerificationResult.builder()
                .status(VerificationResult.VerificationStatus.VALID)
                .storedHash("abc123")
                .calculatedHash("abc123")
                .merkleProofValid(false)
                .build();

        assertFalse(result.isValid());
    }

    @Test
    void isValid_statutMissingLog_neDeclencheAucuneNPESurHashesNull() {
        // Le && court-circuite dès que status != VALID : storedHash/calculatedHash
        // peuvent rester null sans provoquer de NullPointerException.
        VerificationResult result = VerificationResult.builder()
                .status(VerificationResult.VerificationStatus.MISSING_LOG)
                .build();

        assertFalse(result.isValid());
    }

    @Test
    void verificationStatus_getDisplayName_retourneLeLibelleAttendu() {
        assertEquals("✅ Valid",
                VerificationResult.VerificationStatus.VALID.getDisplayName());
        assertEquals("❌ Log not found",
                VerificationResult.VerificationStatus.MISSING_LOG.getDisplayName());
        assertEquals("❌ Hash mismatch",
                VerificationResult.VerificationStatus.HASH_MISMATCH.getDisplayName());
        assertEquals("❌ Merkle proof invalid",
                VerificationResult.VerificationStatus.MERKLE_INVALID.getDisplayName());
        assertEquals("❌ Verification error",
                VerificationResult.VerificationStatus.ERROR.getDisplayName());
    }
}
