package com.raids.pkmn.niveles.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;

import com.raids.pkmn.niveles.web.NivelesController;

/**
 * Tests de integración de {@link NivelesController}: listado y autenticación.
 */
@SpringBootTest(properties = {"pokemon.api.base-url=http://127.0.0.1:1", "pokemon.api.refresh-on-startup=false"})
@AutoConfigureMockMvc
@Testcontainers
class NivelesControllerTest {

    /** PostgreSQL efímero (misma imagen que el stack de desarrollo); {@code @ServiceConnection} cablea el datasource. */
    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.0");

    @Autowired
    private MockMvc mockMvc;

    private static final RequestPostProcessor AUTHENTICATED =
            SecurityMockMvcRequestPostProcessors.user("test-user");

    @Test
    void listNivelesReturnsActiveCatalog() throws Exception {
        // Catálogo sembrado por Flyway desde Gimnasios.xlsx: 8 niveles, 7 activos
        // ("Nivel 2" está inactiva) en el orden del archivo.
        mockMvc.perform(get("/api/v1/niveles").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[0].id").exists())
                .andExpect(jsonPath("$[0].nivel").doesNotExist())
                .andExpect(jsonPath("$[0].descripcion").value("Nivel 1"))
                .andExpect(jsonPath("$[0].icono").exists())
                .andExpect(jsonPath("$[0].estado").value("A"))
                .andExpect(jsonPath("$[4].descripcion").value("MEGA"))
                .andExpect(jsonPath("$[6].descripcion").value("Nivel 6"));
    }

    @Test
    void unauthenticatedRequestReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/niveles"))
                .andExpect(status().isUnauthorized());
    }
}
