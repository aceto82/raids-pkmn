package com.raids.pkmn.gym.adapter.in.web;

import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Tests de integración de {@link GymController}: listado paginado con tope de
 * tamaño de página y parámetros de paginación inválidos
 * (change harden-pagination-and-exception-handling).
 */
@SpringBootTest(properties = {"pokemon.api.base-url=http://127.0.0.1:1", "pokemon.api.refresh-on-startup=false"})
@AutoConfigureMockMvc
@Testcontainers
class GymControllerTest {

    /** PostgreSQL efímero (misma imagen que el stack de desarrollo); {@code @ServiceConnection} cablea el datasource. */
    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.0");

    @Autowired
    private MockMvc mockMvc;

    private static final RequestPostProcessor AUTHENTICATED =
            SecurityMockMvcRequestPostProcessors.user("test-user");

    @Test
    void listGymsReturnsPaginatedContent() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.pageSize").isNumber());
    }

    @Test
    void listGymsWithNegativePageReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/gyms?page=-1").with(AUTHENTICATED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void listGymsWithNegativeSizeReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/gyms?size=-5").with(AUTHENTICATED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void listCitiesReturnsDistinctSeededCities() throws Exception {
        mockMvc.perform(get("/api/v1/gyms/cities").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").value(org.hamcrest.Matchers.contains("Barrancabermeja")));
    }

    @Test
    void listCitiesRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/gyms/cities"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listGymsWithOversizedSizeIsClampedToMax() throws Exception {
        mockMvc.perform(get("/api/v1/gyms?size=1000000").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageSize").value(100))
                .andExpect(jsonPath("$.content.length()").value(lessThanOrEqualTo(100)));
    }
}
