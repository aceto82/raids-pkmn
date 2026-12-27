package com.raids.pkmn.security;

import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import tools.jackson.databind.ObjectMapper;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

/**
 * Servicio OIDC que deriva las autoridades de los roles de realm de Keycloak
 * ({@code realm_access.roles} del ID token) como autoridades de autorización.
 * Los roles del realm ya se nombran con el prefijo de Spring Security
 * ({@code ROLE_USER}, {@code ROLE_ADMIN}), así que la autoridad se toma del
 * nombre tal cual, sin prefijar. No llama al endpoint de userinfo: los roles
 * viajan en el ID token, y el nombre de usuario es {@code preferred_username}.
 * Sin {@code realm_access} el usuario queda como usuario común (sin autoridades).
 */
public class KeycloakOidcUserService implements OAuth2UserService<OidcUserRequest, OidcUser> {

    @Override
    @SuppressWarnings("unchecked")
    public OidcUser loadUser(OidcUserRequest request) {
        OidcIdToken idToken = request.getIdToken();
        List<GrantedAuthority> authorities = new ArrayList<>();
        Object realmAccess = idToken.getClaims().get("realm_access");
        if (realmAccess == null) {
            // Keycloak no siempre incluye realm_access en el ID token (depende de
            // mappers del cliente); el access token sí lo trae siempre. Se decodifica
            // su payload sin verificar firma: proviene de la misma respuesta del
            // endpoint de token ya validada por el flujo OIDC, y la identidad sigue
            // anclada en el ID token.
            realmAccess = decodeAccessTokenClaims(request.getAccessToken().getTokenValue())
                    .get("realm_access");
        }
        if (realmAccess instanceof Map<?, ?> realmAccessMap
                && realmAccessMap.get("roles") instanceof Collection<?> roleNames) {
            for (Object role : roleNames) {
                if (role instanceof String name && !name.isBlank()) {
                    authorities.add(new SimpleGrantedAuthority(name));
                }
            }
        }
        return new DefaultOidcUser(authorities, idToken, "preferred_username");
    }

    /** Decodifica el payload (segundo segmento) de un JWT como mapa de claims. */
    private Map<String, Object> decodeAccessTokenClaims(String tokenValue) {
        try {
            String[] parts = tokenValue.split("\\.");
            if (parts.length != 3) {
                return Map.of();
            }
            return new ObjectMapper().readValue(
                    Base64.getUrlDecoder().decode(parts[1]), Map.class);
        } catch (RuntimeException ex) {
            return Map.of();
        }
    }
}
