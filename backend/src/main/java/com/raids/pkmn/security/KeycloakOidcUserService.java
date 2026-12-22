package com.raids.pkmn.security;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

/**
 * Servicio OIDC que deriva las autoridades de los roles de realm de Keycloak
 * ({@code realm_access.roles} del ID token) a {@code ROLE_*}. No llama al
 * endpoint de userinfo: los roles viajan en el ID token, y el nombre de
 * usuario es {@code preferred_username}. Sin {@code realm_access} el usuario
 * queda como usuario común (sin autoridades).
 */
public class KeycloakOidcUserService implements OAuth2UserService<OidcUserRequest, OidcUser> {

    @Override
    @SuppressWarnings("unchecked")
    public OidcUser loadUser(OidcUserRequest request) {
        OidcIdToken idToken = request.getIdToken();
        List<GrantedAuthority> authorities = new ArrayList<>();
        Object realmAccess = idToken.getClaims().get("realm_access");
        if (realmAccess instanceof Map<?, ?> realmAccessMap
                && realmAccessMap.get("roles") instanceof Collection<?> roleNames) {
            for (Object role : roleNames) {
                if (role instanceof String name && !name.isBlank()) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + name));
                }
            }
        }
        return new DefaultOidcUser(authorities, idToken, "preferred_username");
    }
}
