package com.raids.pkmn.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.containsString;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;

import com.raids.pkmn.security.ReturnUrlFilter;
import com.raids.pkmn.support.MockAuthorizationServer;
import com.raids.pkmn.support.SharedPostgres;

/**
 * Tests de integración de la seguridad: acceso sin sesión, redirección al login,
 * establecimiento de sesión tras el callback, CORS con credenciales y logout.
 */
// management.server.port=8080 (igual que server.port) para que MockMvc alcance
// los endpoints de Actuator: en producción viven en el puerto de management 9000
// (change add-backend-observability), cuyo aislamiento se verifica en
// ManagementPortIsolationTest con servidor real.
@SpringBootTest(properties = {"pokemon.api.base-url=http://127.0.0.1:1",
        "pokemon.api.refresh-enabled=false",
        "management.server.port=8080"})
@AutoConfigureMockMvc
class KeycloakSecurityConfigTest {

    private static final String FRONTEND_ORIGIN = "http://localhost:4200";

    private static final MockAuthorizationServer AUTHORIZATION_SERVER = MockAuthorizationServer.start();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SimpleUrlAuthenticationSuccessHandler oauth2SuccessHandler;

    @DynamicPropertySource
    static void oauth2Properties(DynamicPropertyRegistry registry) {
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

    @Test
    void unauthenticatedApiRequestReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/gyms"))
                .andExpect(status().isUnauthorized());
    }

    /**
     * Los endpoints de perfil de usuario (change add-user-profile) exigen sesión:
     * sin autenticación, GET y PATCH /api/v1/users/me responden 401, igual que el
     * resto de la API (/api/**). GET /api/v1/me sigue protegido sin cambios.
     */
    @Test
    void userProfileEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(patch("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"preferredCity\":\"Bucaramanga\",\"team\":\"red\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/me"))
                .andExpect(status().isUnauthorized());
    }

    /**
     * Health check sondeable sin sesión (change harden-backend-robustness, spec
     * backend-observability): responde el estado agregado sin detalles de componentes.
     */
    @Test
    void healthEndpointIsAccessibleWithoutSession() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
    }

    /**
     * Métricas Prometheus sin sesión (change add-backend-observability, spec
     * backend-observability): el scraper de la red interna las consume sin
     * sesión; el puerto de management no se publica ni se proxéa (design D1).
     */
    @Test
    void prometheusEndpointIsAccessibleWithoutSession() throws Exception {
        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("jvm_")));
    }

    /**
     * Superficie operativa acotada (change add-backend-observability): fuera de
     * health y métricas, Actuator no está expuesto
     * (management.endpoints.web.exposure.include=health,prometheus). Sin sesión,
     * la cadena de seguridad corta antes del dispatcher con una redirección al
     * login (302): el cliente nunca recibe datos operativos, ni con 200 ni con
     * ningún otro cuerpo.
     */
    @Test
    void otherActuatorEndpointsAreNotExposed() throws Exception {
        mockMvc.perform(get("/actuator/env")).andExpect(status().isFound());
        mockMvc.perform(get("/actuator/info")).andExpect(status().isFound());
        mockMvc.perform(get("/actuator/metrics")).andExpect(status().isFound());
    }

    /**
     * Documentación OpenAPI pública sin sesión (change
     * add-openapi-and-problem-detail, spec {@code api-documentation}): el
     * documento se sirve sin redirigir al login, mientras la API misma
     * (/api/**) sigue requiriendo autenticación.
     */
    @Test
    void apiDocsAreAccessibleWithoutSessionButApiRemainsProtected() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists())
                .andExpect(jsonPath("$.paths['/api/v1/raids']").exists());

        mockMvc.perform(get("/api/v1/gyms"))
                .andExpect(status().isUnauthorized());
    }

    /**
     * Superficie pública de raids (change add-public-raid-share-view, task 2.2):
     * el detalle de una raid por id y su página de compartir se sirven sin sesión.
     * Un id con shape distinto no casa con el patrón público.
     */
    @Test
    void publicRaidEndpointsAreAccessibleWithoutSession() throws Exception {
        UUID id = UUID.randomUUID();

        // Sin sesión se alcanza el caso de uso: con un id inexistente responde 404
        // (no 401), lo que prueba que la petición pasó la autorización.
        mockMvc.perform(get("/api/v1/raids/{id}", id))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/r/{id}", id))
                .andExpect(status().isNotFound());
    }

    /**
     * El listado, el stream SSE y las mutaciones siguen autenticados: el patrón
     * público está acotado a un UUID y no cubre {@code /api/v1/raids/stream}.
     */
    @Test
    void raidListAndStreamRemainProtectedWithoutSession() throws Exception {
        mockMvc.perform(get("/api/v1/raids"))
                .andExpect(status().isUnauthorized());

        MvcResult stream = mockMvc.perform(get("/api/v1/raids/stream")).andReturn();
        assertThat(stream.getResponse().getStatus()).isNotEqualTo(200);

        mockMvc.perform(post("/api/v1/raids"))
                .andExpect(status().isUnauthorized());
    }

    /**
     * La documentación OpenAPI generada expone los endpoints de perfil de usuario
     * (change add-user-profile): GET y PATCH /api/v1/users/me aparecen en el
     * documento servido en /v3/api-docs.
     */
    @Test
    void apiDocumentationExposesUserProfileEndpoints() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/users/me'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/users/me'].patch").exists());
    }

    /**
     * El resto de la superficie de Actuator no es pública: sin sesión no se sirven
     * datos operativos (la respuesta no es 200; hoy, redirección al login).
     */
    @Test
    void otherActuatorEndpointsAreNotPublic() throws Exception {
        MvcResult result = mockMvc.perform(get("/actuator/metrics")).andReturn();
        assertThat(result.getResponse().getStatus()).isNotEqualTo(200);
    }

    @Test
    void loginRedirectPointsToKeycloakAuthorizationEndpoint() throws Exception {
        MvcResult result = mockMvc.perform(get("/oauth2/authorization/keycloak"))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        String location = result.getResponse().getRedirectedUrl();
        assertThat(location).contains("/realms/" + MockAuthorizationServer.REALM + "/protocol/openid-connect/auth");

        MultiValueMap<String, String> queryParams = queryParams(result);
        assertThat(queryParams.getFirst("client_id")).isEqualTo(MockAuthorizationServer.CLIENT_ID);
        assertThat(queryParams.getFirst("redirect_uri")).isEqualTo("http://localhost/oauth2/callback");
        assertThat(queryParams.getFirst("scope")).contains("openid");
        assertThat(queryParams.getFirst("state")).isNotBlank();
        assertThat(queryParams.getFirst("nonce")).isNotBlank();
    }

    @Test
    void corsAllowsConfiguredFrontendOriginWithCredentials() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").header(HttpHeaders.ORIGIN, FRONTEND_ORIGIN))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONTEND_ORIGIN))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));
    }

    /**
     * Headers de seguridad explícitos (change harden-security-headers, spec
     * backend-api-security): el conjunto se fija en KeycloakSecurityConfig y se
     * verifica aquí; un cambio de defaults en una versión futura de Spring Security
     * que altere este conjunto debe hacer fallar este test.
     */
    @Test
    void securityHeadersAreExplicitOnHttpResponse() throws Exception {
        mockMvc.perform(get("/api/v1/gyms"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(header().string("Permissions-Policy", "camera=(), microphone=(), geolocation=()"))
                .andExpect(header().string("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate"))
                .andExpect(header().string("X-XSS-Protection", "0"))
                // HSTS solo sobre HTTPS y sin CSP (ausencia deliberada, design D2/D3).
                .andExpect(header().doesNotExist("Strict-Transport-Security"))
                .andExpect(header().doesNotExist("Content-Security-Policy"));
    }

    /**
     * HSTS solo se emite sobre HTTPS (change harden-security-headers, design D2):
     * MockMvc propaga {@code request.isSecure()} mediante {@code secure(true)}, que
     * es lo que comprueba el {@code SecureRequestMatcher} del HstsHeaderWriter.
     */
    @Test
    void hstsHeaderIsSentOnlyOverHttps() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").secure(true))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Strict-Transport-Security", "max-age=31536000 ; includeSubDomains"));
    }

    @Test
    void loginFlowEstablishesSessionAndAllowsApiAccess() throws Exception {
        MockHttpSession session = login();

        mockMvc.perform(get("/api/v1/gyms").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void homeRedirectsToFrontendWhenReturnUrlInSession() throws Exception {
        MockHttpSession session = login();
        session.setAttribute(ReturnUrlFilter.SESSION_ATTRIBUTE, FRONTEND_ORIGIN);

        MvcResult result = mockMvc.perform(get("/").session(session))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        assertThat(result.getResponse().getRedirectedUrl()).isEqualTo(FRONTEND_ORIGIN);
    }

    @Test
    void homeRedirectsToDefaultFrontendOriginWhenNoReturnUrl() throws Exception {
        MockHttpSession session = login();

        MvcResult result = mockMvc.perform(get("/").session(session))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        assertThat(result.getResponse().getRedirectedUrl()).isEqualTo(FRONTEND_ORIGIN);
    }

    @Test
    void homeRedirectsToLoginWhenUnauthenticated() throws Exception {
        MvcResult result = mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        assertThat(result.getResponse().getRedirectedUrl()).isEqualTo("/oauth2/authorization/keycloak");
    }

    @Test
    void logoutInvalidatesSessionAndRedirectsToKeycloak() throws Exception {
        MockHttpSession session = login();

        MvcResult result = mockMvc.perform(post("/logout").session(session))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        assertThat(result.getResponse().getRedirectedUrl())
                .contains("/realms/" + MockAuthorizationServer.REALM + "/protocol/openid-connect/logout")
                .contains("client_id=" + MockAuthorizationServer.CLIENT_ID);
        assertThat(session.isInvalid()).isTrue();

        mockMvc.perform(get("/api/v1/gyms"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRedirectIncludesIdTokenHintAndPostLogoutRedirectUri() throws Exception {
        MockHttpSession session = login();

        MvcResult result = mockMvc.perform(post("/logout").session(session))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        MultiValueMap<String, String> queryParams = queryParams(result);
        assertThat(result.getResponse().getRedirectedUrl())
                .contains("/realms/" + MockAuthorizationServer.REALM + "/protocol/openid-connect/logout");
        assertThat(queryParams.getFirst("client_id")).isEqualTo(MockAuthorizationServer.CLIENT_ID);
        // Sin id_token_hint, Keycloak muestra una página de confirmación y la sesión SSO
        // sobrevive; post_logout_redirect_uri devuelve al usuario al frontend.
        assertThat(queryParams.getFirst("id_token_hint")).isNotBlank();
        assertThat(queryParams.getFirst("post_logout_redirect_uri")).isEqualTo(FRONTEND_ORIGIN);
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void logoutViaGetDoesNotTerminateSession() throws Exception {
        MockHttpSession session = login();

        // GET /logout no casa con el LogoutFilter: cae al DispatcherServlet sin handler.
        mockMvc.perform(get("/logout").session(session))
                .andExpect(status().isNotFound());

        assertThat(session.isInvalid()).isFalse();
        mockMvc.perform(get("/api/v1/gyms").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void callbackWithoutAuthorizationCodeReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/oauth2/callback").param("state", "invalid-state"))
                .andExpect(status().isUnauthorized());
    }

    /**
     * Change fix-post-login-redirect (test focalizado): el success handler del login
     * OAuth 2.0 redirige a la raíz del backend ignorando la petición guardada en el
     * RequestCache (design D4.1).
     */
    @Test
    void oauth2SuccessHandlerIgnoresSavedRequest() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/gyms");
        request.setSession(new MockHttpSession());
        MockHttpServletResponse response = new MockHttpServletResponse();

        // Simula lo que hace el filtro al denegar: la petición queda guardada en la sesión.
        HttpSessionRequestCache requestCache = new HttpSessionRequestCache();
        requestCache.saveRequest(request, response);
        assertThat(requestCache.getRequest(request, response)).isNotNull();

        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                "test-user", "n/a", List.of(new SimpleGrantedAuthority("ROLE_USER")));
        oauth2SuccessHandler.onAuthenticationSuccess(request, response, authentication);

        // El destino es la raíz del backend (HomeController la resuelve), no la URL guardada.
        assertThat(response.getRedirectedUrl()).isEqualTo("/");
    }

    /**
     * Change fix-post-login-redirect (integración, design D4.2): reproduce la cadena del
     * bug — petición de API no autenticada (queda guardada en el RequestCache de la
     * sesión) seguida del login completo con ESA misma sesión. El redirect post-login
     * debe ir a la raíz del backend y no a la petición de API guardada.
     */
    @Test
    void postLoginRedirectGoesToBackendRootNotSavedApiRequest() throws Exception {
        // 1. Petición de API no autenticada con sesión propia: 401 y la petición queda
        //    guardada en el RequestCache de esa sesión.
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(get("/api/v1/gyms").session(session))
                .andExpect(status().isUnauthorized());

        MockHttpServletRequest probe = new MockHttpServletRequest("GET", "/api/v1/gyms");
        probe.setSession(session);
        assertThat(new HttpSessionRequestCache().getRequest(probe, new MockHttpServletResponse()))
                .as("la petición denegada debe quedar guardada en la sesión")
                .isNotNull();

        // 2. Login completo con la misma sesión (state y saved-request conviven).
        MvcResult authorizationResult = mockMvc.perform(get("/oauth2/authorization/keycloak").session(session))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        MultiValueMap<String, String> queryParams = queryParams(authorizationResult);
        String state = URLDecoder.decode(queryParams.getFirst("state"), StandardCharsets.UTF_8);
        AUTHORIZATION_SERVER.nonce(queryParams.getFirst("nonce"));

        MvcResult callbackResult = mockMvc.perform(get("/oauth2/callback")
                        .param("code", "test-authorization-code")
                        .param("state", state)
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        // 3. El redirect post-login va a la raíz del backend (HomeController resolverá la
        //    returnUrl), NO a la petición de API guardada.
        assertThat(callbackResult.getResponse().getRedirectedUrl()).isEqualTo("/");
    }

    /**
     * Recorre el flujo completo: redirección a Keycloak, callback con el authorization
     * code y exchange del código por tokens contra el servidor de autorización de prueba.
     */
    private MockHttpSession login() throws Exception {
        MvcResult authorizationResult = mockMvc.perform(get("/oauth2/authorization/keycloak"))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        MockHttpSession session = (MockHttpSession) authorizationResult.getRequest().getSession(false);
        assertThat(session).isNotNull();

        MultiValueMap<String, String> queryParams = queryParams(authorizationResult);
        String state = URLDecoder.decode(queryParams.getFirst("state"), StandardCharsets.UTF_8);
        String nonce = queryParams.getFirst("nonce");
        assertThat(state).isNotBlank();
        assertThat(nonce).isNotBlank();
        AUTHORIZATION_SERVER.nonce(nonce);

        MvcResult callbackResult = mockMvc.perform(get("/oauth2/callback")
                        .param("code", "test-authorization-code")
                        .param("state", state)
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        MockHttpSession authenticatedSession = (MockHttpSession) callbackResult.getRequest().getSession(false);
        assertThat(authenticatedSession).isNotNull();
        return authenticatedSession;
    }

    private static MultiValueMap<String, String> queryParams(MvcResult result) {
        return UriComponentsBuilder.fromUriString(result.getResponse().getRedirectedUrl())
                .build()
                .getQueryParams();
    }
}
