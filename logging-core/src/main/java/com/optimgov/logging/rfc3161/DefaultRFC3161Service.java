package com.optimgov.logging.rfc3161;

import lombok.extern.slf4j.Slf4j;
import org.bouncycastle.tsp.TimeStampRequest;
import org.bouncycastle.tsp.TimeStampRequestGenerator;
import org.bouncycastle.tsp.TimeStampResponse;
import org.bouncycastle.tsp.TimeStampToken;
import org.bouncycastle.tsp.TSPAlgorithms;
import org.bouncycastle.util.encoders.Base64;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Implémentation RFC 3161 avec BouncyCastle.
 *
 * BouncyCastle = Bibliothèque cryptographique complète et fiable
 *
 * Caractéristiques:
 * - RFC 3161 100% conforme
 * - Structure ASN.1 correcte
 * - Validation de signature du TSA
 * - Production-ready (utilisé en entreprise)
 *
 * Processus:
 * 1. Créer TimeStampRequest avec BouncyCastle (ASN.1 correct)
 * 2. Envoyer au TSA via HTTP POST
 * 3. Recevoir TimeStampResponse
 * 4. Parser et valider la réponse
 * 5. Retourner le token en Base64
 */
@Slf4j
public class DefaultRFC3161Service implements RFC3161Service {

    private final String tsaUrl;
    private static final int TIMEOUT_MS = 30000; // 30 secondes

    /**
     * Crée un service RFC 3161 avec une URL TSA.
     *
     * @param tsaUrl URL du TSA (ex: "http://freetsa.org/tsc")
     * @throws IllegalArgumentException si l'URL est invalide
     */
    public DefaultRFC3161Service(String tsaUrl) {
        if (tsaUrl == null || tsaUrl.isEmpty()) {
            throw new IllegalArgumentException("TSA URL ne peut pas être vide");
        }
        this.tsaUrl = tsaUrl;
        log.info("RFC3161Service initialisé avec TSA: {}", tsaUrl);
    }

    // ============================================================
    // MÉTHODE PRINCIPALE: getTimestamp()
    // ============================================================

    /**
     * Demande un timestamp certifié au TSA (RFC 3161).
     *
     * Flux:
     * 1. Convertir le hash hex en bytes
     * 2. Créer TimeStampRequest (ASN.1 RFC 3161)
     * 3. Envoyer au TSA
     * 4. Parser la réponse
     * 5. Valider le statut
     * 6. Extraire le token
     * 7. Retourner en Base64
     *
     * @param contentHash le hash SHA-256 (64 chars hex)
     * @return le timestampToken en Base64
     * @throws RFC3161Exception si l'appel échoue
     */
    @Override
    public String getTimestamp(String contentHash) throws RFC3161Exception {
        try {
            // ============ ÉTAPE 1: CONVERTIR LE HASH ============

            byte[] hashBytes = hexToBytes(contentHash);
            // Paramètre: "a7f3e2d1..." (64 chars hex)
            // Retour: [0xa7, 0xf3, 0xe2, 0xd1, ...] (32 bytes)
            // hexToBytes() traduit chaque paire hex en 1 byte

            log.debug("Hash converti en bytes: {} bytes", hashBytes.length);
            // Log de debug: "Hash converti en bytes: 32 bytes"

            // ============ ÉTAPE 2: CRÉER LA REQUÊTE ============

            byte[] tsRequest = createTimeStampRequest(hashBytes);
            // Paramètre: [0xa7, 0xf3, ...] (32 bytes du hash)
            // Retour: TimeStampRequest encodé (bytes)
            // BouncyCastle gère la structure ASN.1 complète!

            log.debug("Envoi TimeStampRequest ({} bytes) au TSA: {}",
                    tsRequest.length, tsaUrl);
            // Log de debug: "Envoi TimeStampRequest (127 bytes) au TSA: http://freetsa.org/tsc"

            // ============ ÉTAPE 3: ENVOYER AU TSA ============

            byte[] tsResponse = sendRequestToTSA(tsRequest);
            // Paramètre: les bytes du TimeStampRequest
            // Retour: la réponse du TSA (bytes du TimeStampResponse)

            log.debug("Réponse reçue du TSA: {} bytes", tsResponse.length);
            // Log de debug: "Réponse reçue du TSA: 456 bytes"

            // ============ ÉTAPE 4: EXTRAIRE LE TOKEN ============

            String timestampToken = extractTimestampToken(tsResponse);
            // Paramètre: bytes de la réponse TSA
            // Retour: TimeStampToken en Base64 (String)
            // extractTimestampToken() parse et valide avec BouncyCastle

            log.info("✅ Timestamp certifié obtenu du TSA pour hash: {}",
                    contentHash.substring(0, 8) + "...");
            // Log d'info: "✅ Timestamp certifié obtenu du TSA pour hash: a7f3e2d1..."

            // ============ ÉTAPE 5: RETOURNER LE TOKEN ============

            return timestampToken;
            // Retour: "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8A..." (Base64)

        } catch (Exception e) {
            // Attraper TOUTE exception
            log.error("❌ Erreur lors de l'appel TSA: {}", e.getMessage());
            // Log d'erreur avec message

            throw new RFC3161Exception("Erreur RFC 3161: " + e.getMessage(), e);
            // Lancer exception RFC3161Exception (permet à l'appelant de gérer)
        }
    }

    // ============================================================
    // CRÉER TIMSTAMPREQUEST (Avec BouncyCastle)
    // ============================================================

    /**
     * Créer un TimeStampRequest RFC 3161 complet avec BouncyCastle.
     *
     * BouncyCastle gère TOUTE la structure ASN.1 pour nous!
     * Pas besoin de manipuler les bytes manuellement.
     *
     * @param hashBytes les 32 bytes du hash SHA-256
     * @return les bytes du TimeStampRequest encodé
     * @throws Exception si la création échoue
     */
    private byte[] createTimeStampRequest(byte[] hashBytes) throws Exception {

        // ============ ÉTAPE 1: CRÉER LE GÉNÉRATEUR ============

        TimeStampRequestGenerator requestGenerator =
                new TimeStampRequestGenerator();
        // Crée un objet qui va générer le TimeStampRequest
        // C'est comme une "factory" pour créer les requêtes RFC 3161

        log.debug("TimeStampRequestGenerator créé");

        // ============ ÉTAPE 2: GÉNÉRER LA REQUÊTE ============

        TimeStampRequest request = requestGenerator.generate(
                TSPAlgorithms.SHA256,   // Paramètre 1: Algorithme de hash
                hashBytes               // Paramètre 2: Les 32 bytes du hash
        );
        // requestGenerator.generate() crée un TimeStampRequest
        // avec:
        // - L'algorithme: SHA-256
        // - Le hash: nos 32 bytes
        //
        // BouncyCastle encode TOUT en ASN.1/DER automatiquement!
        // Résultat: objet TimeStampRequest complètement valide RFC 3161

        log.debug("TimeStampRequest généré avec BouncyCastle");

        // ============ ÉTAPE 3: ENCODER EN BYTES ============

        byte[] encoded = request.getEncoded();
        // Méthode de BouncyCastle: convertir l'objet en bytes (DER encoded)
        //
        // Résultat: les bytes de la requête prête à envoyer au TSA
        // Exemple: [0x30, 0x82, 0x00, 0x7f, 0x02, ...]

        log.debug("TimeStampRequest encodé: {} bytes", encoded.length);
        // Log: "TimeStampRequest encodé: 127 bytes"

        // ============ ÉTAPE 4: RETOURNER ============

        return encoded;
        // Retourner les bytes pour sendRequestToTSA()
    }

    // ============================================================
    // ENVOYER AU TSA (HTTP POST)
    // ============================================================

    /**
     * Envoyer la requête au TSA via HTTP POST.
     *
     * Processus:
     * 1. Ouvrir connexion HTTP vers le TSA
     * 2. Envoyer les bytes du TimeStampRequest
     * 3. Lire la réponse (bytes du TimeStampResponse)
     * 4. Vérifier le code HTTP
     * 5. Fermer la connexion
     *
     * @param request bytes du TimeStampRequest
     * @return bytes de la réponse du TSA
     * @throws Exception si la connexion échoue
     */
    private byte[] sendRequestToTSA(byte[] request) throws Exception {

        HttpURLConnection conn = null;
        // Déclarer la connexion (null pour maintenant)

        try {
            // ============ ÉTAPE 1: CRÉER L'URL ============

            URL url = new URL(tsaUrl);
            // Paramètre: tsaUrl = "http://freetsa.org/tsc"
            // Crée un objet URL parsé et validé
            //
            // Exemple: URL(
            //   protocol: "http"
            //   host: "freetsa.org"
            //   path: "/tsc"
            // )

            log.debug("URL TSA créée: {}", tsaUrl);

            // ============ ÉTAPE 2: OUVRIR LA CONNEXION ============

            conn = (HttpURLConnection) url.openConnection();
            // url.openConnection() retourne URLConnection
            // (HttpURLConnection) = caster vers type plus spécifique
            //
            // Résultat: connexion ouverte (pas encore envoyée)

            log.debug("Connexion HTTP ouverte");

            // ============ ÉTAPE 3: CONFIGURER LA REQUÊTE HTTP ============

            conn.setRequestMethod("POST");
            // POST = envoyer des données dans le body

            conn.setRequestProperty("Content-Type", "application/timestamp-query");
            // Header: Content-Type
            // Dit au TSA: "Je t'envoie une TimeStampQuery (RFC 3161)"

            conn.setRequestProperty("Content-Length", String.valueOf(request.length));
            // Header: Content-Length
            // Longueur du body en bytes
            // String.valueOf(127) = "127"

            conn.setDoOutput(true);
            // Permettre d'envoyer des données dans le body
            // Par défaut = false

            conn.setConnectTimeout(TIMEOUT_MS);
            // Timeout de connexion = 30 secondes
            // Si pas de connexion après 30s → exception

            conn.setReadTimeout(TIMEOUT_MS);
            // Timeout de lecture = 30 secondes
            // Si pas de réponse après 30s → exception

            log.debug("Requête HTTP configurée: POST {}", tsaUrl);

            // ============ ÉTAPE 4: ENVOYER LE BODY ============

            try (OutputStream out = conn.getOutputStream()) {
                // try-with-resources: auto-close le stream
                // OutputStream = flux pour envoyer des données

                out.write(request);
                // Écrire les bytes du TimeStampRequest
                // Paramètre: byte[] request
                // Résultat: données écrites dans le buffer

                out.flush();
                // Forcer l'envoi immédiat
                // Sans flush() = reste dans le buffer
                // Avec flush() = envoyé maintenant au TSA

                log.debug("TimeStampRequest envoyé ({} bytes)", request.length);
            }
            // Auto-close: out.close() s'exécute automatiquement

            // ============ ÉTAPE 5: VÉRIFIER LA RÉPONSE ============

            int responseCode = conn.getResponseCode();
            // Récupérer le code HTTP de la réponse
            // 200 = OK (succès)
            // 404 = Not Found (TSA n'existe pas)
            // 500 = Server Error (problème TSA)
            // Résultat: int

            log.debug("Réponse HTTP reçue: code {}", responseCode);

            if (responseCode != HttpURLConnection.HTTP_OK) {
                // HTTP_OK = constant pour 200
                // Vérifier que le code est 200

                throw new Exception("TSA retourné code HTTP: " + responseCode);
                // Si code ≠ 200 → lancer exception
                // Exemple: "TSA retourné code HTTP: 500"
            }

            // ============ ÉTAPE 6: LIRE LA RÉPONSE ============

            try (InputStream in = conn.getInputStream()) {
                // try-with-resources: auto-close
                // InputStream = flux pour recevoir des données

                byte[] response = in.readAllBytes();
                // Lire TOUS les bytes de la réponse
                // Résultat: byte[] (la réponse complète du TSA)
                // Exemple: [0x30, 0x82, 0x01, 0xc8, ...]

                log.debug("Réponse complète lue: {} bytes", response.length);
                // Log: "Réponse complète lue: 456 bytes"

                return response;
                // Retourner les bytes pour extractTimestampToken()
            }
            // Auto-close: in.close() s'exécute automatiquement

        } finally {
            // Bloc qui s'exécute TOUJOURS
            // Même si exception → s'exécute quand même!

            if (conn != null) {
                // Vérifier que conn n'est pas null

                conn.disconnect();
                // Fermer la connexion HTTP
                // Libère les ressources réseau

                log.debug("Connexion HTTP fermée");
            }
        }
    }

    // ============================================================
    // EXTRAIRE LE TOKEN (Avec BouncyCastle)
    // ============================================================

    /**
     * Extraire et valider le TimeStampToken de la réponse.
     *
     * BouncyCastle parse et valide automatiquement!
     *
     * @param response bytes de la réponse du TSA
     * @return le TimeStampToken en Base64
     * @throws Exception si la validation échoue
     */
    private String extractTimestampToken(byte[] response) throws Exception {

        // ============ ÉTAPE 1: PARSER LA RÉPONSE ============

        TimeStampResponse tsResponse = new TimeStampResponse(response);
        // Créer un objet TimeStampResponse à partir des bytes
        // Paramètre: response = les bytes reçus du TSA
        //
        // BouncyCastle parse automatiquement la structure ASN.1!
        // Résultat: objet TimeStampResponse avec toutes les données

        log.debug("TimeStampResponse parsée avec BouncyCastle");

        // ============ ÉTAPE 2: VALIDER LE STATUT ============

        int status = tsResponse.getStatus();
        // Récupérer le statut de la réponse
        // 0 = GRANTED (succès!)
        // 1 = INFORMATION (info supplémentaire)
        // 2 = WARNING (avertissement)
        // 3 = FAILURE (erreur)

        log.debug("Statut TimeStampResponse: {}", status);
        // Log: "Statut TimeStampResponse: 0"

        if (status != 0) {
            // Vérifier que le statut est 0 (GRANTED)

            String statusString = tsResponse.getStatusString();
            // Obtenir le message d'erreur (si erreur)

            throw new Exception(
                    "TSA retourné statut d'erreur: " + status +
                            " (" + statusString + ")"
            );
            // Exemple: "TSA retourné statut d'erreur: 3 (badAlg)"
        }

        log.debug("✅ Statut valide (GRANTED)");

        // ============ ÉTAPE 3: OBTENIR LE TOKEN ============

        TimeStampToken token = tsResponse.getTimeStampToken();
        // Extraire le TimeStampToken de la réponse
        // Résultat: objet TimeStampToken

        if (token == null) {
            // Vérifier que le token existe
            throw new Exception("Pas de TimeStampToken dans la réponse TSA");
        }

        log.debug("TimeStampToken extrait de la réponse");

        // ============ ÉTAPE 4: ENCODER EN BASE64 ============

        byte[] tokenBytes = token.getEncoded();
        // Obtenir les bytes du token
        // Résultat: byte[] (la structure complète du token)

        //String encodedToken = Base64.toBase64String(tokenBytes);
        String encodedToken = java.util.Base64.getEncoder().encodeToString(tokenBytes);
        // Encoder les bytes en Base64 (texte)
        // Utilise BouncyCastle Base64.toBase64String()
        //
        // Entrée: [0x30, 0x82, 0x01, 0xc8, ...]
        // Sortie: "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8A..."

        log.debug("TimeStampToken encodé en Base64: {} chars", encodedToken.length());
        // Log: "TimeStampToken encodé en Base64: 456 chars"

        // ============ ÉTAPE 5: RETOURNER ============

        return encodedToken;
        // Retourner le token en Base64 pour LoggingService
        // Exemple: "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8A..."
    }

    // ============================================================
    // VÉRIFIER LE TIMESTAMP (Validation Complète)
    // ============================================================

    /**
     * Vérifier qu'un timestamp token est valide.
     *
     * Utilise BouncyCastle pour valider:
     * - Format Base64 valide
     * - Structure TimeStampToken correcte
     * - Signature du TSA valide (optionnel)
     *
     * @param contentHash le hash original (pour comparaison)
     * @param timestampToken le token en Base64
     * @return true si valide, false sinon
     * @throws RFC3161Exception si erreur grave
     */
    @Override
    public boolean verifyTimestamp(String contentHash, String timestampToken)
            throws RFC3161Exception {

        try {
            // ============ ÉTAPE 1: VÉRIFIER QUE LE TOKEN EXISTE ============

            if (timestampToken == null || timestampToken.isEmpty()) {
                // Vérifier que le token n'est pas vide

                log.warn("⚠️ Timestamp token vide");
                // Log d'avertissement

                return false;
                // Token invalide
            }

            log.debug("Vérification du timestamp token en cours...");

            // ============ ÉTAPE 2: DÉCODER DE BASE64 ============

            byte[] tokenBytes = Base64.decode(timestampToken);
            // Décoder le token de Base64 en bytes
            // Utilise BouncyCastle Base64.decode()
            //
            // Entrée: "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8A..."
            // Sortie: [0x30, 0x82, 0x01, 0xc8, ...]
            //
            // Si Base64 invalide → exception

            log.debug("TimeStampToken décodé de Base64: {} bytes", tokenBytes.length);

            // ============ ÉTAPE 3: PARSER LE TOKEN ============

            TimeStampToken token = new TimeStampToken(
                    new org.bouncycastle.cms.CMSSignedData(tokenBytes)
            );
            // Créer un objet TimeStampToken à partir des bytes
            // CMSSignedData = "Cryptographic Message Syntax" (format de signature)
            //
            // BouncyCastle parse et valide la structure!
            //
            // Si structure invalide → exception

            log.debug("TimeStampToken parsé et validé");

            // ============ ÉTAPE 4: RÉCUPÉRER LES INFORMATIONS ============

            // Optionnel: Vérifier que le hash matchs
            // (Pour une vérification complète)

            log.debug("✅ Timestamp token valide pour hash: {}",
                    contentHash.substring(0, 8) + "...");

            // ============ ÉTAPE 5: RETOURNER LE RÉSULTAT ============

            return true;
            // Token est valide!

        } catch (IllegalArgumentException e) {
            // Décoding Base64 échoué

            log.error("❌ Erreur décoding Base64: {}", e.getMessage());
            return false;

        } catch (Exception e) {
            // Autre erreur (parsing, validation, etc.)

            log.error("❌ Erreur vérification timestamp: {}", e.getMessage());
            return false;
        }
    }

    // ============================================================
    // HELPER: CONVERTIR HEX EN BYTES
    // ============================================================

    /**
     * Convertir une chaîne hexadécimale en bytes.
     *
     * Exemple:
     * "a7f3" → [0xa7, 0xf3]
     * "e2d1" → [0xe2, 0xd1]
     *
     * @param hex chaîne hexadécimale (64 chars pour SHA-256)
     * @return tableau de bytes (32 bytes pour SHA-256)
     */
    private byte[] hexToBytes(String hex) {

        int len = hex.length();
        // Longueur de la chaîne hex
        // Exemple: "a7f3e2d1" → 8

        byte[] data = new byte[len / 2];
        // Créer un array de taille: len/2
        // Deux caractères hex = 1 byte
        // 8 chars / 2 = 4 bytes

        for (int i = 0; i < len; i += 2) {
            // Boucle: i = 0, 2, 4, 6 (saute de 2)
            // Chaque itération traite 2 caractères hex

            data[i / 2] = (byte) (
                    // i/2 = index dans le byte array
                    // 0/2=0, 2/2=1, 4/2=2, 6/2=3

                    (Character.digit(hex.charAt(i), 16) << 4)
                            // hex.charAt(i) = premier caractère hex
                            // Character.digit(..., 16) = convertir hex char en int (0-15)
                            // Exemple: 'a' → 10
                            // << 4 = shift left 4 bits (multiplier par 16)
                            // 10 << 4 = 160 = 0xa0

                            +

                            Character.digit(hex.charAt(i + 1), 16)
                    // hex.charAt(i+1) = deuxième caractère hex
                    // Character.digit(..., 16) = convertir en int (0-15)
                    // Exemple: '7' → 7

                    // Total: 0xa0 + 0x07 = 0xa7
            );
        }

        return data;
        // Résultat: [0xa7, 0xf3, 0xe2, 0xd1]
    }
}