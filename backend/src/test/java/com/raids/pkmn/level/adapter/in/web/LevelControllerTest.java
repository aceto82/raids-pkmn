package com.raids.pkmn.level.adapter.in.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.raids.pkmn.support.SharedPostgres;

/**
 * Tests de integración de {@link LevelController}: listado y autenticación.
 */
@SpringBootTest(properties = {"pokemon.api.base-url=http://127.0.0.1:1", "pokemon.api.refresh-enabled=false"})
@AutoConfigureMockMvc
class LevelControllerTest {

    /** PostgreSQL efímero compartido (misma imagen que el stack de desarrollo). */
    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", SharedPostgres.INSTANCE::getJdbcUrl);
        registry.add("spring.datasource.username", SharedPostgres.INSTANCE::getUsername);
        registry.add("spring.datasource.password", SharedPostgres.INSTANCE::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    private static final RequestPostProcessor AUTHENTICATED =
            SecurityMockMvcRequestPostProcessors.user("test-user");

    @Test
    void listLevelsReturnsActiveCatalog() throws Exception {
        // Catálogo sembrado por Flyway desde Gimnasios.xlsx: 8 niveles, 7 activos
        // ("Nivel 2" está inactiva) en el orden del archivo.
        mockMvc.perform(get("/api/v1/levels").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[0].id").exists())
                .andExpect(jsonPath("$[0].description").value("Nivel 1"))
                .andExpect(jsonPath("$[0].icon").exists())
                .andExpect(jsonPath("$[0].status").value("A"))
                .andExpect(jsonPath("$[4].description").value("MEGA"))
                .andExpect(jsonPath("$[6].description").value("Nivel 6"));
    }

    @Test
    void unauthenticatedRequestReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/levels"))
                .andExpect(status().isUnauthorized());
    }
}