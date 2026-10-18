package com.raids.pkmn.gym.web;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Tests de integración de la API de gimnasios contra los datos precargados en gyms.json (6 gimnasios).
 */
@SpringBootTest
@AutoConfigureMockMvc
class GymControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listWithoutFiltersReturnsAllItems() throws Exception {
        mockMvc.perform(get("/api/v1/gyms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(6))
                .andExpect(jsonPath("$.totalElements").value(6))
                .andExpect(jsonPath("$.content[0].name").exists())
                .andExpect(jsonPath("$.content[0].coordinates.latitude").exists())
                .andExpect(jsonPath("$.content[0].coordinates.longitude").exists());
    }

    @Test
    void filterByCityReturnsOnlyMatchingCity() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("city", "Madrid"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[*].city", everyItem(is("Madrid"))));
    }

    @Test
    void filterByLevelReturnsOnlyMatchingLevel() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("level", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(3))
                .andExpect(jsonPath("$.content[*].raidLevel", everyItem(is(5))));
    }

    @Test
    void filterByCityAndLevelAppliesBothFilters() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("city", "Tokyo").param("level", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(3))
                .andExpect(jsonPath("$.content[0].city").value("Tokyo"))
                .andExpect(jsonPath("$.content[0].raidLevel").value(3));
    }

    @Test
    void detailOfExistingGymReturnsFullData() throws Exception {
        mockMvc.perform(get("/api/v1/gyms/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").exists())
                .andExpect(jsonPath("$.address").exists())
                .andExpect(jsonPath("$.city").value("Madrid"))
                .andExpect(jsonPath("$.raidLevel").value(5))
                .andExpect(jsonPath("$.coordinates.latitude").exists());
    }

    @Test
    void detailOfUnknownGymReturns404() throws Exception {
        mockMvc.perform(get("/api/v1/gyms/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void paginationReturnsCorrectMetadata() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("page", "1").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(6))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.pageNumber").value(1))
                .andExpect(jsonPath("$.pageSize").value(10))
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void invalidPaginationReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").exists());
    }
}
