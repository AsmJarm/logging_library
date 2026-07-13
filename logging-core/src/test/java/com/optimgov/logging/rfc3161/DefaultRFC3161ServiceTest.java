package com.optimgov.logging.rfc3161;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.bouncycastle.asn1.ASN1ObjectIdentifier;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.AlgorithmIdentifier;
import org.bouncycastle.asn1.x509.BasicConstraints;
import org.bouncycastle.asn1.x509.ExtendedKeyUsage;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.KeyPurposeId;
import org.bouncycastle.cert.jcajce.JcaCertStore;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.cms.SignerInfoGenerator;
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.DigestCalculatorProvider;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.operator.jcajce.JcaDigestCalculatorProviderBuilder;
import org.bouncycastle.tsp.TSPAlgorithms;
import org.bouncycastle.tsp.TimeStampRequest;
import org.bouncycastle.tsp.TimeStampResponse;
import org.bouncycastle.tsp.TimeStampResponseGenerator;
import org.bouncycastle.tsp.TimeStampTokenGenerator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Security;
import java.security.cert.X509Certificate;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires pour DefaultRFC3161Service.
 *
 * Pourquoi un faux serveur TSA local plutôt qu'un mock ?
 * -------------------------------------------------------
 * getTimestamp() encode une vraie requête ASN.1 (BouncyCastle), l'envoie en
 * HTTP POST, puis parse/valide une vraie réponse ASN.1. Un simple mock de
 * RFC3161Service (comme utilisé dans LoggingServiceTest) ne passe JAMAIS par
 * ce code -> d'où le 1% de couverture sur le package rfc3161.
 *
 * Ici on démarre un serveur HTTP local (com.sun.net.httpserver, inclus dans
 * le JDK, aucune dépendance supplémentaire) qui joue le rôle du TSA et
 * répond avec un vrai TimeStampToken signé par un certificat auto-signé
 * généré pour le test. Cela exécute réellement createTimeStampRequest(),
 * sendRequestToTSA(), extractTimestampToken() et hexToBytes().
 */
class DefaultRFC3161ServiceTest {

    private static HttpServer fakeTsaServer;
    private static String tsaUrl;
    private static KeyPair tsaKeyPair;
    private static X509Certificate tsaCertificate;

    private static final String SAMPLE_HASH_HEX =
            "a7f3e2d1b4c5f6a7e8d9c0b1a2f3e4d5c6b7a8f9e0d1c2b3a4f5e6d7c8b9a0f1";

    @BeforeAll
    static void startFakeTsaServer() throws Exception {
        Security.addProvider(new BouncyCastleProvider());

        tsaKeyPair = generateKeyPair();
        tsaCertificate = generateSelfSignedTsaCertificate(tsaKeyPair);

        fakeTsaServer = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        fakeTsaServer.createContext("/tsc", new GrantedTsaHandler());
        fakeTsaServer.createContext("/tsc-error", new ErrorTsaHandler());
        fakeTsaServer.setExecutor(null);
        fakeTsaServer.start();

        int port = fakeTsaServer.getAddress().getPort();
        tsaUrl = "http://localhost:" + port + "/tsc";
    }

    @AfterAll
    static void stopFakeTsaServer() {
        if (fakeTsaServer != null) {
            fakeTsaServer.stop(0);
        }
    }

    // ================= CONSTRUCTEUR =================

    @Test
    void constructeur_urlNull_lanceIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> new DefaultRFC3161Service(null));
    }

    @Test
    void constructeur_urlVide_lanceIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> new DefaultRFC3161Service(""));
    }

    @Test
    void constructeur_urlValide_creeInstance() {
        DefaultRFC3161Service service = new DefaultRFC3161Service(tsaUrl);
        assertNotNull(service);
    }

    // ================= getTimestamp() - CAS NOMINAL =================

    @Test
    void getTimestamp_reponseTsaValide_retourneTokenBase64() throws Exception {
        DefaultRFC3161Service service = new DefaultRFC3161Service(tsaUrl);

        String token = service.getTimestamp(SAMPLE_HASH_HEX);

        assertNotNull(token);
        assertFalse(token.isEmpty());
        assertDoesNotThrow(() -> java.util.Base64.getDecoder().decode(token));
    }

    // ================= getTimestamp() - CAS D'ERREUR =================

    @Test
    void getTimestamp_codeHttpErreur_lanceRFC3161Exception() {
        int port = fakeTsaServer.getAddress().getPort();
        DefaultRFC3161Service service =
                new DefaultRFC3161Service("http://localhost:" + port + "/tsc-error");

        RFC3161Exception ex = assertThrows(RFC3161Exception.class,
                () -> service.getTimestamp(SAMPLE_HASH_HEX));

        assertTrue(ex.getMessage().contains("Erreur RFC 3161"));
        assertNotNull(ex.getCause());
    }

    @Test
    void getTimestamp_serveurInjoignable_lanceRFC3161Exception() {
        // Port 1 en local : personne n'écoute -> connexion refusée immédiatement
        // (pas besoin d'attendre le timeout de 30s configuré dans le service)
        DefaultRFC3161Service service =
                new DefaultRFC3161Service("http://localhost:1/tsc");

        assertThrows(RFC3161Exception.class,
                () -> service.getTimestamp(SAMPLE_HASH_HEX));
    }

    @Test
    void getTimestamp_hashDeLongueurImpaire_lanceRFC3161Exception() {
        DefaultRFC3161Service service = new DefaultRFC3161Service(tsaUrl);

        // "abc" a une longueur impaire -> hexToBytes() plante sur hex.charAt(i+1)
        assertThrows(RFC3161Exception.class,
                () -> service.getTimestamp("abc"));
    }

    @Test
    void getTimestamp_hashNull_lanceRFC3161Exception() {
        DefaultRFC3161Service service = new DefaultRFC3161Service(tsaUrl);

        assertThrows(RFC3161Exception.class,
                () -> service.getTimestamp(null));
    }

    // ================= verifyTimestamp() =================

    @Test
    void verifyTimestamp_tokenNull_retourneFalse() throws Exception {
        DefaultRFC3161Service service = new DefaultRFC3161Service(tsaUrl);
        assertFalse(service.verifyTimestamp(SAMPLE_HASH_HEX, null));
    }

    @Test
    void verifyTimestamp_tokenVide_retourneFalse() throws Exception {
        DefaultRFC3161Service service = new DefaultRFC3161Service(tsaUrl);
        assertFalse(service.verifyTimestamp(SAMPLE_HASH_HEX, ""));
    }

    @Test
    void verifyTimestamp_base64Invalide_retourneFalse() throws Exception {
        DefaultRFC3161Service service = new DefaultRFC3161Service(tsaUrl);
        // Longueur incorrecte pour du Base64 -> échec de décodage
        assertFalse(service.verifyTimestamp(SAMPLE_HASH_HEX, "abc"));
    }

    @Test
    void verifyTimestamp_base64ValideMaisStructureInvalide_retourneFalse() throws Exception {
        DefaultRFC3161Service service = new DefaultRFC3161Service(tsaUrl);
        // Base64 valide mais le contenu n'est pas un TimeStampToken/CMS valide
        String fauxToken = java.util.Base64.getEncoder()
                .encodeToString("ceci n'est pas un token TSA".getBytes());

        assertFalse(service.verifyTimestamp(SAMPLE_HASH_HEX, fauxToken));
    }

    @Test
    void verifyTimestamp_tokenValideGenereParVraiFlux_retourneTrue() throws Exception {
        DefaultRFC3161Service service = new DefaultRFC3161Service(tsaUrl);

        String token = service.getTimestamp(SAMPLE_HASH_HEX);

        assertTrue(service.verifyTimestamp(SAMPLE_HASH_HEX, token));
    }

    // ================= HELPERS : génération clé/certificat TSA =================

    private static KeyPair generateKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA", "BC");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    private static X509Certificate generateSelfSignedTsaCertificate(KeyPair keyPair) throws Exception {
        X500Name issuer = new X500Name("CN=Fake TSA Test");
        BigInteger serial = BigInteger.valueOf(System.currentTimeMillis());
        Date notBefore = new Date(System.currentTimeMillis() - 60_000L);
        Date notAfter = new Date(System.currentTimeMillis() + 365L * 24 * 60 * 60 * 1000);

        JcaX509v3CertificateBuilder certBuilder = new JcaX509v3CertificateBuilder(
                issuer, serial, notBefore, notAfter, issuer, keyPair.getPublic());

        // Extension obligatoire pour un certificat TSA : Extended Key Usage = timeStamping (critique)
        certBuilder.addExtension(Extension.extendedKeyUsage, true,
                new ExtendedKeyUsage(KeyPurposeId.id_kp_timeStamping));
        certBuilder.addExtension(Extension.basicConstraints, true,
                new BasicConstraints(false));

        ContentSigner signer = new JcaContentSignerBuilder("SHA256withRSA")
                .setProvider("BC")
                .build(keyPair.getPrivate());

        return new JcaX509CertificateConverter().setProvider("BC")
                .getCertificate(certBuilder.build(signer));
    }

    private static byte[] buildGrantedResponse(byte[] requestBytes) throws Exception {
        TimeStampRequest tsRequest = new TimeStampRequest(requestBytes);

        DigestCalculatorProvider digestCalculatorProvider =
                new JcaDigestCalculatorProviderBuilder().setProvider("BC").build();

        ContentSigner signer = new JcaContentSignerBuilder("SHA256withRSA")
                .setProvider("BC")
                .build(tsaKeyPair.getPrivate());

        SignerInfoGenerator signerInfoGenerator = new JcaSignerInfoGeneratorBuilder(digestCalculatorProvider)
                .build(signer, tsaCertificate);

        TimeStampTokenGenerator tokenGenerator = new TimeStampTokenGenerator(
                signerInfoGenerator,
                digestCalculatorProvider.get(new AlgorithmIdentifier(TSPAlgorithms.SHA256)),
                new ASN1ObjectIdentifier("1.2.3.4.5")); // OID de policy arbitraire pour le test

        tokenGenerator.addCertificates(new JcaCertStore(List.of(tsaCertificate)));

        TimeStampResponseGenerator responseGenerator =
                new TimeStampResponseGenerator(tokenGenerator, TSPAlgorithms.ALLOWED);

        TimeStampResponse response = responseGenerator.generate(
                tsRequest, BigInteger.valueOf(System.currentTimeMillis()), new Date());

        return response.getEncoded();
    }

    // ================= HANDLERS HTTP DU FAUX TSA =================

    private static class GrantedTsaHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            try {
                byte[] requestBytes = exchange.getRequestBody().readAllBytes();
                byte[] responseBytes = buildGrantedResponse(requestBytes);

                exchange.getResponseHeaders().add("Content-Type", "application/timestamp-reply");
                exchange.sendResponseHeaders(200, responseBytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(responseBytes);
                }
            } catch (Exception e) {
                exchange.sendResponseHeaders(500, -1);
                exchange.close();
            }
        }
    }

    private static class ErrorTsaHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getRequestBody().readAllBytes(); // consommer le body envoyé
            exchange.sendResponseHeaders(500, -1);
            exchange.close();
        }
    }
}
