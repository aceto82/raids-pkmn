package com.raids.pkmn.pokemon.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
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
import org.springframework.test.web.servlet.MvcResult;

import com.raids.pkmn.support.SharedPostgres;

/**
 * Tests de integración de {@link PokemonController}: listado, búsqueda, detalle,
 * no encontrado y autenticación.
 */
@SpringBootTest(properties = {"pokemon.api.base-url=http://127.0.0.1:1", "pokemon.api.refresh-enabled=false"})
@AutoConfigureMockMvc
class PokemonControllerTest {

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
    void listPokemonsReturnsPaginatedContent() throws Exception {
        mockMvc.perform(get("/api/v1/pokemons").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(greaterThan(0)))
                .andExpect(jsonPath("$.content[0].id").exists())
                .andExpect(jsonPath("$.content[0].name").exists())
                .andExpect(jsonPath("$.content[0].spriteUrl").exists())
                .andExpect(jsonPath("$.content[0].types").isArray())
                .andExpect(jsonPath("$.totalElements").isNumber())
                .andExpect(jsonPath("$.totalPages").isNumber())
                .andExpect(jsonPath("$.pageNumber").isNumber())
                .andExpect(jsonPath("$.pageSize").isNumber());
    }

    @Test
    void listPokemonsWithNegativePageReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/pokemons?page=-1").with(AUTHENTICATED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void listPokemonsWithNegativeSizeReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/pokemons?size=-5").with(AUTHENTICATED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void listPokemonsWithZeroSizeReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/pokemons?size=0").with(AUTHENTICATED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void listPokemonsWithOversizedSizeIsClampedToMax() throws Exception {
        mockMvc.perform(get("/api/v1/pokemons?size=1000000").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageSize").value(100))
                .andExpect(jsonPath("$.content.length()").value(lessThanOrEqualTo(100)));
    }

    @Test
    void searchPokemonsFiltersByNameCaseInsensitive() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/pokemons").param("search", "charizard")
                        .with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(greaterThan(0)))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).containsIgnoringCase("charizard");
    }

    @Test
    void searchPokemonsReturnsEmptyListWhenNoMatch() throws Exception {
        mockMvc.perform(get("/api/v1/pokemons").param("search", "xxxxnoexiste")
                        .with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void getPokemonReturnsDetailWithSprites() throws Exception {
        mockMvc.perform(get("/api/v1/pokemons/1").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").isNotEmpty())
                .andExpect(jsonPath("$.sprites.front_default").exists())
                .andExpect(jsonPath("$.sprites.front_shiny").exists())
                .andExpect(jsonPath("$.types").isArray());
    }

    @Test
    void getPokemonReturnsNotFoundWhenItDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/v1/pokemons/999999").with(AUTHENTICATED))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void unauthenticatedRequestReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/pokemons"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedDetailRequestReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/pokemons/1"))
                .andExpect(status().isUnauthorized());
    }
}
