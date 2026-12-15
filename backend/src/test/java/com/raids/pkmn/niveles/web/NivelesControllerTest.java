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

import com.raids.pkmn.niveles.web.NivelesController;

/**
 * Tests de integración de {@link NivelesController}: listado y autenticación.
 */
@SpringBootTest
@AutoConfigureMockMvc
class NivelesControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private static final RequestPostProcessor AUTHENTICATED =
            SecurityMockMvcRequestPostProcessors.user("test-user");

    @Test
    void listNivelesReturnsCatalog() throws Exception {
        mockMvc.perform(get("/api/v1/niveles").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nivel").value(1))
                .andExpect(jsonPath("$[0].descripcion").exists())
                .andExpect(jsonPath("$[0].icono").exists())
                .andExpect(jsonPath("$[4].nivel").value(5));
    }

    @Test
    void unauthenticatedRequestReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/niveles"))
                .andExpect(status().isUnauthorized());
    }
}
