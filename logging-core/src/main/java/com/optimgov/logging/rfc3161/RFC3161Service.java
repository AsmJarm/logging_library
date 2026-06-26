package com.optimgov.logging.rfc3161;

/**
 * Service RFC 3161 - Horodatage certifié par une autorité de temps (TSA).
 *
 * RFC 3161 permet d'obtenir un timestamp certifié pour une donnée.
 *
 * Processus:
 * 1. Application a un contentHash (ex: "a7f3e2d1...")
 * 2. Envoyer au TSA (Time Stamp Authority)
 * 3. TSA répond avec timestampToken (proof signé)
 * 4. Stocker le token avec le log
 *
 * Avantage: Non-repudiation temporelle
 * - Impossible de nier que le log existait à cet instant précis
 * - Prouvable par tiers (TSA)
 *
 * Vrai TSA à utiliser: http://freetsa.org/tsc
 */
public interface RFC3161Service {

    /**
     * Demande un timestamp certifié au TSA.
     *
     * @param contentHash le hash du contenu à horodater
     * @return le timestampToken (proof du TSA)
     * @throws RFC3161Exception si l'appel TSA échoue
     */
    String getTimestamp(String contentHash) throws RFC3161Exception;

    /**
     * Vérifie qu'un timestamp token est valide.
     *
     * @param contentHash le hash original
     * @param timestampToken le token du TSA
     * @return true si valide, false sinon
     * @throws RFC3161Exception si la vérification échoue
     */
    boolean verifyTimestamp(String contentHash, String timestampToken) throws RFC3161Exception;
}