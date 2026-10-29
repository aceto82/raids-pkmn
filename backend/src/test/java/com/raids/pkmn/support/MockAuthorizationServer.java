package com.raids.pkmn.support;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Servidor de autorización OIDC de prueba: expone los endpoints de token, userinfo y
 * JWKS de un realm de Keycloak para ejercitar el flujo completo sin un Keycloak real.
 */
public final class MockAuthorizationServer implements AutoCloseable {

    public static final String REALM = "raid-pkm-realm";
    public static final String CLIENT_ID = "test-client";

    private static final String OIDC_BASE_PATH = "/realms/" + REALM + "/protocol/openid-connect";

    private final HttpServer server;
    private final RSAKey rsaKey;
    private final RSASSASigner signer;

    private volatile String nonce;

    private MockAuthorizationServer(HttpServer server, RSAKey rsaKey) throws Exception {
        this.server = server;
        this.rsaKey = rsaKey;
        this.signer = new RSASSASigner(rsaKey);
    }

    public static MockAuthorizationServer start() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            var keyPair = generator.generateKeyPair();
            RSAKey rsaKey = new RSAKey.Builder((RSAPublicKey) keyPair.getPublic())
                    .privateKey((RSAPrivateKey) keyPair.getPrivate())
                    .keyID("test-key")
                    .algorithm(JWSAlgorithm.RS256)
                    .build();

            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            MockAuthorizationServer authorizationServer = new MockAuthorizationServer(server, rsaKey);
            server.createContext(OIDC_BASE_PATH + "/token", authorizationServer::handleToken);
            server.createContext(OIDC_BASE_PATH + "/userinfo", authorizationServer::handleUserInfo);
            server.createContext(OIDC_BASE_PATH + "/certs", authorizationServer::handleJwks);
            server.start();
            return authorizationServer;
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo arrancar el servidor de autorización de prueba", ex);
        }
    }

    public String baseUrl() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    public String authorizationUri() {
        return baseUrl() + OIDC_BASE_PATH + "/auth";
    }

    public String tokenUri() {
        return baseUrl() + OIDC_BASE_PATH + "/token";
    }

    public String userInfoUri() {
        return baseUrl() + OIDC_BASE_PATH + "/userinfo";
    }

    public String jwkSetUri() {
        return baseUrl() + OIDC_BASE_PATH + "/certs";
    }

    public String logoutUri() {
        return baseUrl() + OIDC_BASE_PATH + "/logout";
    }

    /**
     * Guarda el nonce emitido en la petición de autorización para incluirlo en el
     * id_token, tal como exige la validación OIDC de Spring Security.
     */
    public void nonce(String nonce) {
        this.nonce = nonce;
    }

    @Override
    public void close() {
        server.stop(0);
    }

    private void handleToken(HttpExchange exchange) throws IOException {
        exchange.getRequestBody().readAllBytes();
        String body = """
                {"access_token":"test-access-token","token_type":"Bearer","expires_in":300,\
                "id_token":"%s"}""".formatted(idToken());
        respond(exchange, body);
    }

    private void handleUserInfo(HttpExchange exchange) throws IOException {
        respond(exchange, """
                {"sub":"test-user","preferred_username":"raid-tester","name":"Raid Tester"}""");
    }

    private void handleJwks(HttpExchange exchange) throws IOException {
        respond(exchange, "{\"keys\":[" + rsaKey.toPublicJWK().toJSONString() + "]}");
    }

    private String idToken() {
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(baseUrl() + "/realms/" + REALM)
                .subject("test-user")
                .audience(CLIENT_ID)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(300)))
                .claim("preferred_username", "raid-tester")
                .claim("nonce", nonce)
                .build();
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(rsaKey.getKeyID()).build(), claims);
        try {
            jwt.sign(signer);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo firmar el id_token de prueba", ex);
        }
        return jwt.serialize();
    }

    private static void respond(HttpExchange exchange, String body) throws IOException {
        byte[] payload = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, payload.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(payload);
        }
    }
}
