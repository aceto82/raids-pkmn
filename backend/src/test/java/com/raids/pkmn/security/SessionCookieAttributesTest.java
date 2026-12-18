package com.raids.pkmn.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;

/**
 * Tests de los atributos de la cookie de sesión endurecida (change
 * harden-session-cookie-and-document-csrf, hallazgo B5 del informe):
 * {@code SameSite=Lax} y {@code HttpOnly} explícitos vía
 * {@code server.servlet.session.cookie}.
 *
 * Requiere el contenedor real ({@code RANDOM_PORT}): MockMvc no emite
 * {@code Set-Cookie} (la emite el contenedor servlet al crear la sesión), de modo
 * que los atributos sólo son observables contra Tomcat embebido.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"pokemon.api.base-url=http://127.0.0.1:1", "pokemon.api.refresh-on-startup=false"})
@Testcontainers
class SessionCookieAttributesTest {

    /** PostgreSQL efímero (misma imagen que el stack de desarrollo); {@code @ServiceConnection} cablea el datasource. */
    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.0");

    @LocalServerPort
    private int port;

    /**
     * GET /oauth2/authorization/keycloak crea la sesión (state/nonce del flujo OIDC)
     * y responde 302 hacia el endpoint de autorización; la redirección no se sigue.
     * Tomcat emite la JSESSIONID con los atributos configurados en
     * {@code server.servlet.session.cookie}.
     */
    @Test
    void sessionCookieIsIssuedWithSameSiteLaxAndHttpOnly() throws Exception {
        try (HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .build()) {
            HttpResponse<String> response = client.send(
                    HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/oauth2/authorization/keycloak"))
                            .GET()
                            .build(),
                    HttpResponse.BodyHandlers.ofString());

            assertThat(response.statusCode()).isEqualTo(302);
            String setCookie = response.headers().firstValue("Set-Cookie").orElseThrow(
                    () -> new AssertionError("La respuesta no emitió cookie de sesión"));
            assertThat(setCookie).contains("JSESSIONID");
            assertThat(setCookie).contains("SameSite=Lax");
            assertThat(setCookie).contains("HttpOnly");
        }
    }
}
