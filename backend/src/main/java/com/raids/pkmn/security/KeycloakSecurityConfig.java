package com.raids.pkmn.security;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationEntryPointFailureHandler;
import org.springframework.security.web.authentication.DelegatingAuthenticationEntryPoint;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcherEntry;
import org.springframework.util.StringUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Configuración de seguridad: login OAuth 2.0 / OpenID Connect contra Keycloak,
 * sesión de servidor y CORS con credenciales para el frontend Angular.
 *
 * <p><b>Decisión sobre CSRF</b> (change harden-session-cookie-and-document-csrf,
 * hallazgo B5 del informe de revisión): CSRF se desactiva en {@code /api/**} y en
 * {@code /logout} porque la API la consume una SPA Angular autenticada por cookie de
 * sesión. Las premisas que lo hacen aceptable:
 * <ul>
 *   <li>{@code POST /api/v1/raids} exige cuerpo JSON: un formulario cross-origin no
 *       puede fijar {@code application/json} (request simple → 415/400) y un fetch
 *       con JSON fuerza preflight, bloqueado por la whitelist CORS.</li>
 *   <li>Los endpoints DELETE son inalcanzables por formularios (HTML no soporta
 *       DELETE y {@code HiddenHttpMethodFilter} está deshabilitado) y por fetch
 *       DELETE (preflight).</li>
 *   <li>La superficie restante es {@code POST /api/v1/raids/{id}/confirm} (sin body):
 *       alcanzable por un formulario cross-origin simple solo si el navegador envía
 *       la cookie cross-site —lo que contradice el default Lax de los navegadores
 *       modernos— y el atacante conoce el UUID de una raid activa; el impacto es
 *       menor (la víctima queda "confirmada").</li>
 *   <li>La cookie de sesión se emite con {@code SameSite=Lax} y {@code HttpOnly}
 *       explícitos ({@code server.servlet.session.cookie.*}): la app asume un
 *       despliegue same-site (frontend y API en el mismo registrable domain); los
 *       XHR cross-site no llevan la cookie.</li>
 *   <li>El mismo {@code SameSite=Lax} cubre la exclusión de CSRF de {@code /logout}
 *       (change higiene-menores-backend): un formulario cross-site no lleva la cookie
 *       de sesión, así que el logout forzado cross-site no tiene sesión que invalidar;
 *       el vector residual same-site está aceptado en el modelo de amenaza vigente.</li>
 * </ul>
 *
 * <p><b>Disparador para revisitar la decisión:</b> un despliegue cross-site
 * (frontend y API en registrable domains distintos) o una escalada del modelo de
 * amenaza. En ese caso {@code SameSite=None} + tokens CSRF
 * ({@code CookieCsrfTokenRepository} + interceptor custom en Angular, dado que el
 * XSRF integrado sólo aplica a requests same-origin), o Bearer tokens, pasan a ser
 * requisito.
 *
 * <p><b>Headers de seguridad</b> (change harden-security-headers): la cadena fija de
 * forma explícita los headers de respuesta (ver el bloque {@code headers()} de
 * {@link #filterChain}). {@code Content-Security-Policy} se omite a propósito: la API
 * responde JSON y redirecciones y la interfaz es una SPA separada, de modo que una CSP
 * global rompería la documentación pública de Swagger UI. HSTS solo se emite sobre
 * HTTPS; el despliegue actual es HTTP, sin terminación TLS.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class KeycloakSecurityConfig {

    private static final String API_PATTERN = "/api/**";
    private static final String ACTUATOR_HEALTH_PATTERN = "/actuator/health/**";
    private static final String ACTUATOR_PROMETHEUS_PATTERN = "/actuator/prometheus";
    private static final String API_DOCS_PATTERN = "/v3/api-docs/**";
    private static final String SWAGGER_UI_PATTERN = "/swagger-ui/**";
    private static final String SWAGGER_UI_HTML = "/swagger-ui.html";
    private static final String LOGOUT_PATH = "/logout";
    /**
     * Detalle público de una raid (change add-public-raid-share-view). El segmento
     * está acotado con un UUID a propósito: un patrón {@code /api/v1/raids/*}
     * también capturaría {@code /api/v1/raids/stream} y haría público el SSE.
     * Un id que no sea UUID no casa con el patrón y responde 404 en la API.
     */
    private static final String PUBLIC_RAID_PATTERN = "/api/v1/raids/{id:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}}";
    /** Página de compartir con OpenGraph (mismo acotamiento por UUID que arriba). */
    private static final String SHARE_PAGE_PATTERN = "/r/{id:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}}";
    private static final String LOGIN_PATH = "/oauth2/authorization/keycloak";
    private static final String CALLBACK_PATH = "/oauth2/callback";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           CorsConfigurationSource corsConfigurationSource,
                                           LogoutSuccessHandler keycloakLogoutSuccessHandler,
                                           SimpleUrlAuthenticationSuccessHandler oauth2SuccessHandler) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                // Headers de seguridad explícitos (change harden-security-headers, spec
                // backend-api-security): el conjunto que antes dependía implícitamente de
                // los defaults de Spring Security se fija aquí y se verifica en
                // KeycloakSecurityConfigTest. Content-Security-Policy se omite a
                // propósito: la API responde JSON y redirecciones y la UI es una SPA
                // separada; una CSP global rompería la documentación pública de Swagger
                // UI (design D3). HSTS solo se emite sobre HTTPS (SecureRequestMatcher):
                // el despliegue actual es HTTP; si se añade terminación TLS, revisitar
                // forward-headers y la cookie de sesión (design D2).
                .headers(headers -> headers
                        .contentTypeOptions(Customizer.withDefaults())
                        .xssProtection(Customizer.withDefaults())
                        .cacheControl(Customizer.withDefaults())
                        .httpStrictTransportSecurity(Customizer.withDefaults())
                        .frameOptions(frameOptions -> frameOptions.deny())
                        .referrerPolicy(referrerPolicy -> referrerPolicy.policy(ReferrerPolicy.NO_REFERRER))
                        .permissionsPolicy(permissionsPolicy -> permissionsPolicy
                                .policy("camera=(), microphone=(), geolocation=()")))
                .csrf(csrf -> csrf.ignoringRequestMatchers(
                        PathPatternRequestMatcher.pathPattern(API_PATTERN),
                        // /logout fuera de CSRF: SameSite=Lax impide que un formulario
                        // cross-site lleve la cookie de sesión (ver javadoc de la clase).
                        PathPatternRequestMatcher.pathPattern(LOGOUT_PATH)))
                .authorizeHttpRequests(auth -> auth
                        // Superficie operativa sin sesión (change add-backend-observability):
                        // health y métricas, ambos en el puerto de management interno (9000,
                        // no publicado ni proxied; el scraper de Prometheus los consume por la
                        // red interna de Docker). El patrón /** también cubre /actuator/health
                        // a secas; el resto de Actuator ni está expuesto
                        // (management.endpoints.web.exposure.include=health,prometheus).
                        .requestMatchers(
                                PathPatternRequestMatcher.pathPattern(ACTUATOR_HEALTH_PATTERN),
                                PathPatternRequestMatcher.pathPattern(ACTUATOR_PROMETHEUS_PATTERN))
                        .permitAll()
                        // Documentación OpenAPI pública (change add-openapi-and-problem-detail):
                        // el contrato de la API se puede consultar sin sesión, igual que el
                        // health check; la API misma (/api/**) sigue autenticada.
                        .requestMatchers(
                                PathPatternRequestMatcher.pathPattern(API_DOCS_PATTERN),
                                PathPatternRequestMatcher.pathPattern(SWAGGER_UI_PATTERN),
                                PathPatternRequestMatcher.pathPattern(SWAGGER_UI_HTML))
                        .permitAll()
                        // Superficie pública de raids (change add-public-raid-share-view):
                        // solo el detalle de una raid por id y la página de compartir.
                        // El listado, el stream y las mutaciones siguen autenticados.
                        .requestMatchers(HttpMethod.GET, PUBLIC_RAID_PATTERN, SHARE_PAGE_PATTERN)
                        .permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(oauth2 -> oauth2
                        .userInfoEndpoint(userInfo -> userInfo
                                .oidcUserService(new KeycloakOidcUserService()))
                        .redirectionEndpoint(redirection -> redirection.baseUri(CALLBACK_PATH))
                        .successHandler(oauth2SuccessHandler)
                        .failureHandler(new AuthenticationEntryPointFailureHandler(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))))
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(
                        new DelegatingAuthenticationEntryPoint(
                                new LoginUrlAuthenticationEntryPoint(LOGIN_PATH),
                                List.of(new RequestMatcherEntry<>(
                                        PathPatternRequestMatcher.pathPattern(API_PATTERN),
                                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))))))
                .logout(logout -> logout
                        // Solo POST: GET /logout no debe procesarse como logout (logout
                        // forzado por navegación GET); la sesión permanece intacta.
                        .logoutRequestMatcher(PathPatternRequestMatcher.pathPattern(HttpMethod.POST, LOGOUT_PATH))
                        .logoutSuccessHandler(keycloakLogoutSuccessHandler)
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID"));
        return http.build();
    }

    /**
     * Success handler del login OAuth 2.0: redirige SIEMPRE a la raíz del backend,
     * ignorando cualquier petición guardada en el {@code RequestCache} (change
     * fix-post-login-redirect).
     *
     * <p>El success handler default de {@code oauth2Login} es
     * {@code SavedRequestAwareAuthenticationSuccessHandler}, que prioriza la primera
     * petición denegada que {@code HttpSessionRequestCache} guarda en la sesión —
     * casi siempre la conexión del stream SSE que el frontend abre al arrancar—. El
     * resultado: tras caducar la sesión, el re-login aterrizaba al user-agent en un
     * endpoint de API (el stream renderizado como documento) en vez del frontend,
     * cortocircuitando {@code HomeController}.
     *
     * <p>Redirigir a {@code /} delega la resolución en {@code HomeController}, que lee
     * la {@code returnUrl} validada en la sesión durante el login (ver
     * {@link ReturnUrlFilter}) o el origen del frontend por defecto. La app es
     * frontend-driven: no hay páginas backend que dependan del redirección a petición
     * guardada.
     */
    @Bean
    public SimpleUrlAuthenticationSuccessHandler oauth2SuccessHandler() {
        return new SimpleUrlAuthenticationSuccessHandler("/");
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(SecurityProperties securityProperties) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(securityProperties.allowedOrigins());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        // Headers explícitos (sin wildcard) porque se permiten credenciales
        // (change harden-configuration-properties-validation): el frontend solo envía
        // Accept (geocoding) y Content-Type (JSON implícito); la sesión viaja por cookie,
        // sin Authorization. Agregar aquí cualquier header nuevo que use el frontend.
        configuration.setAllowedHeaders(List.of("Accept", "Content-Type"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    /**
     * Tras invalidar la sesión local, redirige al endpoint de logout de Keycloak para
     * cerrar también la sesión del proveedor (single sign-out).
     *
     * Envía {@code id_token_hint} (el ID token del usuario) para que Keycloak cierre la
     * sesión SSO sin mostrar una página de confirmación, y {@code post_logout_redirect_uri}
     * para devolver al usuario al frontend tras el logout (la URI debe estar registrada en
     * "Valid post logout redirect URIs" del client de Keycloak).
     */
    @Bean
    public LogoutSuccessHandler keycloakLogoutSuccessHandler(
            @Value("${spring.security.oauth2.client.provider.keycloak.logout-uri:}") String logoutUri,
            @Value("${spring.security.oauth2.client.registration.keycloak.client-id}") String clientId,
            SecurityProperties securityProperties) {
        return (request, response, authentication) -> {
            if (!StringUtils.hasText(logoutUri)) {
                response.sendRedirect("/");
                return;
            }
            UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(logoutUri)
                    .queryParam("client_id", clientId)
                    .queryParam("post_logout_redirect_uri", securityProperties.resolvedFrontendOrigin());
            if (authentication != null && authentication.getPrincipal() instanceof OidcUser oidcUser) {
                builder.queryParam("id_token_hint", oidcUser.getIdToken().getTokenValue());
            }
            response.sendRedirect(builder.build().toUriString());
        };
    }
}
