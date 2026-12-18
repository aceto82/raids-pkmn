package com.raids.pkmn.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Tests de la captura de la URL de retorno en la sesión.
 */
class ReturnUrlFilterTest {

    private static final String LOGIN_PATH = "/oauth2/authorization/keycloak";

    @Test
    void storesReturnUrlInSessionWhenOriginIsAllowed() throws Exception {
        ReturnUrlFilter filter = new ReturnUrlFilter(new SecurityProperties(List.of("http://localhost:4200"), null));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(LOGIN_PATH);
        request.setParameter("returnUrl", "http://localhost:4200");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> {};

        filter.doFilter(request, response, chain);

        assertThat(request.getSession(true).getAttribute(ReturnUrlFilter.SESSION_ATTRIBUTE))
                .isEqualTo("http://localhost:4200");
    }

    @Test
    void doesNotStoreReturnUrlWhenOriginIsNotAllowed() throws Exception {
        ReturnUrlFilter filter = new ReturnUrlFilter(new SecurityProperties(List.of("http://localhost:4200"), null));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(LOGIN_PATH);
        request.setParameter("returnUrl", "https://evil.com");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> {};

        filter.doFilter(request, response, chain);

        assertThat(request.getSession(true).getAttribute(ReturnUrlFilter.SESSION_ATTRIBUTE)).isNull();
    }

    @Test
    void doesNotStoreReturnUrlForNonLoginPath() throws Exception {
        ReturnUrlFilter filter = new ReturnUrlFilter(new SecurityProperties(List.of("http://localhost:4200"), null));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/gyms");
        request.setParameter("returnUrl", "http://localhost:4200");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> {};

        filter.doFilter(request, response, chain);

        assertThat(request.getSession(true).getAttribute(ReturnUrlFilter.SESSION_ATTRIBUTE)).isNull();
    }

    @Test
    void doesNotStoreReturnUrlWhenParameterMissing() throws Exception {
        ReturnUrlFilter filter = new ReturnUrlFilter(new SecurityProperties(List.of("http://localhost:4200"), null));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(LOGIN_PATH);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> {};

        filter.doFilter(request, response, chain);

        assertThat(request.getSession(true).getAttribute(ReturnUrlFilter.SESSION_ATTRIBUTE)).isNull();
    }

    @Test
    void supportsMultipleAllowedOrigins() throws Exception {
        ReturnUrlFilter filter =
                new ReturnUrlFilter(new SecurityProperties(List.of("http://localhost:4200", "http://localhost:3000"), null));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(LOGIN_PATH);
        request.setParameter("returnUrl", "http://localhost:3000");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> {};

        filter.doFilter(request, response, chain);

        assertThat(request.getSession(true).getAttribute(ReturnUrlFilter.SESSION_ATTRIBUTE))
                .isEqualTo("http://localhost:3000");
    }
}
