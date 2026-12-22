package com.raids.pkmn.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

class KeycloakOidcUserServiceTest {

    private final KeycloakOidcUserService service = new KeycloakOidcUserService();

    private OidcUserRequest request(Map<String, Object> claims) {
        OidcIdToken idToken = OidcIdToken.withTokenValue("token")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .audience(List.of("raids-pkmn-backend"))
                .claims(c -> c.putAll(claims))
                .build();
        return new OidcUserRequest(org.springframework.security.oauth2.client.registration.ClientRegistration
                .withRegistrationId("keycloak")
                .clientId("raids-pkmn-backend")
                .authorizationGrantType(org.springframework.security.oauth2.core.AuthorizationGrantType.AUTHORIZATION_CODE)
                .authorizationUri("http://localhost:8080/auth")
                .tokenUri("http://localhost:8080/token")
                .redirectUri("http://localhost:8080/callback")
                .build(),
                new org.springframework.security.oauth2.core.OAuth2AccessToken(
                        org.springframework.security.oauth2.core.OAuth2AccessToken.TokenType.BEARER,
                        "access-token", Instant.now(), Instant.now().plusSeconds(300)), idToken);
    }

    @Test
    void mapsRealmRolesToAuthoritiesAndUsesPreferredUsername() {
        OidcUser user = service.loadUser(request(Map.of(
                "sub", "u1", "preferred_username", "admin1",
                "realm_access", Map.of("roles", List.of("admin", "user")))));

        assertThat(user.getAuthorities()).map(a -> a.getAuthority())
                .containsExactlyInAnyOrder("ROLE_admin", "ROLE_user");
        assertThat(user.getName()).isEqualTo("admin1");
    }

    @Test
    void withoutRealmAccessYieldsNoAuthorities() {
        OidcUser user = service.loadUser(request(Map.of("sub", "u2", "preferred_username", "comun")));

        assertThat(user.getAuthorities()).isEmpty();
        assertThat(user.getName()).isEqualTo("comun");
    }
}
