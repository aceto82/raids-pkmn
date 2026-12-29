package com.raids.pkmn.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.raids.pkmn.support.MockAuthorizationServer;
import com.raids.pkmn.support.SharedPostgres;

/**
 * Aislamiento del puerto de management (change add-backend-observability, spec
 * backend-observability): health y métricas se sirven sin sesión en el puerto de
 * management —9000 en producción, no publicado al host ni proxied— y NO en el
 * puerto de la aplicación. En producción el puerto 8080 del backend tampoco se
 * publica (solo el frontend nginx), de modo que la superficie operativa solo es
 * alcanzable desde la red interna de Docker.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"pokemon.api.base-url=http://127.0.0.1:1",
                "pokemon.api.refresh-enabled=false",
                // Puerto aleatorio: el test verifica el aislamiento, no el valor 9000.
                "management.server.port=0"})
class ManagementPortIsolationTest {

    private static final String FRONTEND_ORIGIN = "http://localhost:4200";

    private static final MockAuthorizationServer AUTHORIZATION_SERVER = MockAuthorizationServer.start();

    @LocalServerPort
    private int applicationPort;

    @LocalManagementPort
    private int managementPort;

    private final HttpClient client = HttpClient.newHttpClient();

    @DynamicPropertySource
    static void datasourceAndOAuth2Properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", SharedPostgres.INSTANCE::getJdbcUrl);
        registry.add("spring.datasource.username", SharedPostgres.INSTANCE::getUsername);
        registry.add("spring.datasource.password", SharedPostgres.INSTANCE::getPassword);
        registry.add("spring.security.oauth2.client.registration.keycloak.client-id",
                () -> MockAuthorizationServer.CLIENT_ID);
        registry.add("spring.security.oauth2.client.registration.keycloak.client-secret", () -> "test-secret");
        registry.add("spring.security.oauth2.client.provider.keycloak.authorization-uri",
                AUTHORIZATION_SERVER::authorizationUri);
        registry.add("spring.security.oauth2.client.provider.keycloak.token-uri",
                AUTHORIZATION_SERVER::tokenUri);
        registry.add("spring.security.oauth2.client.provider.keycloak.user-info-uri",
                AUTHORIZATION_SERVER::userInfoUri);
        registry.add("spring.security.oauth2.client.provider.keycloak.jwk-set-uri",
                AUTHORIZATION_SERVER::jwkSetUri);
        registry.add("spring.security.oauth2.client.provider.keycloak.logout-uri",
                AUTHORIZATION_SERVER::logoutUri);
        registry.add("app.security.allowed-origins", () -> FRONTEND_ORIGIN);
    }

    @AfterAll
    static void stopAuthorizationServer() {
        AUTHORIZATION_SERVER.close();
    }

    private HttpResponse<String> get(int port, String path) throws Exception {
        return client.send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    /**
     * Health y métricas responden sin sesión en el puerto de management
     * (scenarios "Sondeo sin sesión" y "Métricas desde la red interna").
     */
    @Test
    void healthAndMetricsAreServedWithoutSessionOnManagementPort() throws Exception {
        assertThat(get(managementPort, "/actuator/health").statusCode()).isEqualTo(200);
        assertThat(get(managementPort, "/actuator/prometheus").statusCode()).isEqualTo(200);
    }

    /**
     * Los endpoints operativos no se sirven en el puerto de la aplicación
     * (scenario "Métricas sin sesión": fuera de la red interna no hay respuesta).
     */
    @Test
    void actuatorEndpointsAreNotServedOnApplicationPort() throws Exception {
        assertThat(get(applicationPort, "/actuator/health").statusCode()).isEqualTo(404);
        assertThat(get(applicationPort, "/actuator/prometheus").statusCode()).isEqualTo(404);
    }
}
