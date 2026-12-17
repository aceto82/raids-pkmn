package com.raids.pkmn.security;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

/**
 * Configuración tipada de seguridad de la API (change introduce-configuration-properties).
 *
 * <p>Bindea {@code app.security.*} desde {@code application.yml} (la fuente única de
 * configuración; las ENV {@code APP_SECURITY_ALLOWED_ORIGINS} y
 * {@code APP_SECURITY_FRONTEND_ORIGIN} siguen siendo el mecanismo de override).
 * Concentra en un único punto la resolución del origen del frontend que antes estaba
 * repartida entre el logout y el home.
 *
 * @param allowedOrigins orígenes permitidos para CORS y para validar la URL de retorno
 *     del login (el binder convierte el string separado por comas en lista)
 * @param frontendOrigin origen explícito del frontend para {@code post_logout_redirect_uri}
 *     y la redirección por defecto del home; puede estar vacío
 */
@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(List<String> allowedOrigins, String frontendOrigin) {

    /** Default único del origen del frontend (antes vivía también hardcodeado en HomeController). */
    private static final String DEFAULT_FRONTEND_ORIGIN = "http://localhost:4200";

    /**
     * Origen del frontend resuelto (design D2 del change): el explícito
     * {@code frontend-origin} si está definido; si no, el primer {@code allowed-origins};
     * si no, {@value #DEFAULT_FRONTEND_ORIGIN}. Fuente única para la redirección por
     * defecto del home ({@code HomeController}) y el {@code post_logout_redirect_uri}
     * del single sign-out ({@code KeycloakSecurityConfig}).
     */
    public String resolvedFrontendOrigin() {
        if (StringUtils.hasText(frontendOrigin)) {
            return frontendOrigin;
        }
        if (allowedOrigins != null) {
            String first = allowedOrigins.stream().filter(StringUtils::hasText).findFirst().orElse(null);
            if (first != null) {
                return first;
            }
        }
        return DEFAULT_FRONTEND_ORIGIN;
    }
}
