package com.optimgov.logging.audit;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Résultat de vérification d'un log individuel.
 *
 * Contient:
 * - État: VALID, MODIFIED, MISSING
 * - Détails de l'anomalie si detected
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerificationResult {

    /** ID du log vérifié */
    private String logId;

    /** État de la vérification */
    private VerificationStatus status;

    /** Message du résultat */
    private String message;

    /** Hash stocké en BD */
    private String storedHash;

    /** Hash recalculé */
    private String calculatedHash;

    /** Preuve Merkle valide? */
    private boolean merkleProofValid;

    /** Timestamp de vérification */
    private long verificationTimestamp;

    /** Détails d'erreur si anomalie */
    private String errorDetails;

    /**
     * État de la vérification.
     */
    public enum VerificationStatus {
        VALID("✅ Valid"),
        HASH_MISMATCH("❌ Hash mismatch"),
        MERKLE_INVALID("❌ Merkle proof invalid"),
        MISSING_LOG("❌ Log not found"),
        ERROR("❌ Verification error");

        private final String displayName;

        VerificationStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    /**
     * Vérifie si le log est intègre.
     */
    public boolean isValid() {
        return status == VerificationStatus.VALID
                && storedHash.equals(calculatedHash)
                && merkleProofValid;
    }
}
