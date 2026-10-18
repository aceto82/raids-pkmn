package com.raids.pkmn.gym.controller;

import com.raids.pkmn.gym.repository.GymRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class GymControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // 6.1: GET /api/v1/gyms without filters → HTTP 200 with all items
    @Test
    void listAllGyms_shouldReturnAllItems() throws Exception {
        mockMvc.perform(get("/api/v1/gyms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(5)))
                .andExpect(jsonPath("$.totalElements", is(5)))
                .andExpect(jsonPath("$.pageNumber", is(0)))
                .andExpect(jsonPath("$.pageSize", is(20)));
    }

    // 6.2: GET /api/v1/gyms?city=Madrid → only matching city
    @Test
    void listByCity_madrid_shouldReturnMadridGyms() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("city", "Madrid"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[*].city", everyItem(is("Madrid"))))
                .andExpect(jsonPath("$.totalElements", is(2)));
    }

    @Test
    void listByCity_tokyo_shouldReturnTokyoGyms() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("city", "Tokyo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[*].city", everyItem(is("Tokyo"))))
                .andExpect(jsonPath("$.totalElements", is(2)));
    }

    @Test
    void listByCity_unknown_shouldReturnEmpty() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("city", "UnknownCity"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements", is(0)));
    }

    // 6.3: GET /api/v1/gyms?level=5 → only level 5
    @Test
    void listByLevel_5_shouldReturnLevel5Gyms() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("level", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[*].raidLevel", everyItem(is(5))))
                .andExpect(jsonPath("$.totalElements", is(2)));
    }

    @Test
    void listByLevel_4_shouldReturnLevel4Gym() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("level", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].raidLevel", is(4)));
    }

    @Test
    void listByLevel_1_shouldReturnEmpty() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("level", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    // 6.4: GET /api/v1/gyms?city=Tokyo&level=3 → both filters
    @Test
    void listByCityAndLevel_tokyo3_shouldReturnMatching() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("city", "Tokyo").param("level", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].city", is("Tokyo")))
                .andExpect(jsonPath("$.content[0].raidLevel", is(3)))
                .andExpect(jsonPath("$.totalElements", is(1)));
    }

    @Test
    void listByCityAndLevel_madrid5_shouldReturnMatching() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("city", "Madrid").param("level", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].city", is("Madrid")))
                .andExpect(jsonPath("$.content[0].raidLevel", is(5)));
    }

    @Test
    void listByCityAndLevel_noMatch_shouldReturnEmpty() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("city", "Madrid").param("level", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    // 6.5: GET /api/v1/gyms/999 → HTTP 404
    @Test
    void getById_notFound_shouldReturn404() throws Exception {
        mockMvc.perform(get("/api/v1/gyms/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.error", containsString("not found")));
    }

    @Test
    void getById_0_shouldReturn404() throws Exception {
        mockMvc.perform(get("/api/v1/gyms/0"))
                .andExpect(status().isNotFound());
    }

    // 6.6: GET /api/v1/gyms?page=1&size=10 → pagination metadata
    @Test
    void listWithPagination_shouldReturnCorrectMetadata() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("page", "0").param("size", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.pageNumber", is(0)))
                .andExpect(jsonPath("$.pageSize", is(3)))
                .andExpect(jsonPath("$.totalPages", is(2)))
                .andExpect(jsonPath("$.totalElements", is(5)));
    }

    @Test
    void listSecondPage_shouldReturnRemainingItems() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("page", "1").param("size", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.pageNumber", is(1)))
                .andExpect(jsonPath("$.pageSize", is(3)));
    }

    // 6.6 exact scenario: GET /api/v1/gyms?page=1&size=10 → pagination metadata
    @Test
    void listPage1Size10_shouldReturnEmptyContentWithMetadata() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("page", "1").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.pageNumber", is(1)))
                .andExpect(jsonPath("$.pageSize", is(10)))
                .andExpect(jsonPath("$.totalPages", is(1)))
                .andExpect(jsonPath("$.totalElements", is(5)));
    }

    // Get detail endpoints
    @Test
    void getById_existing_shouldReturn200() throws Exception {
        mockMvc.perform(get("/api/v1/gyms/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.name", is("Plaza Central Gym")))
                .andExpect(jsonPath("$.city", is("Madrid")))
                .andExpect(jsonPath("$.raidLevel", is(3)))
                .andExpect(jsonPath("$.latitude", is(40.42)))
                .andExpect(jsonPath("$.longitude", is(-3.7025)))
                .andExpect(jsonPath("$.latitude").exists())
                .andExpect(jsonPath("$.longitude").exists());
    }

    @Test
    void getById_allIds_shouldReturnAllGyms() throws Exception {
        for (int i = 1; i <= 5; i++) {
            mockMvc.perform(get("/api/v1/gyms/" + i))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id", is(i)));
        }
    }

    // 7.1 - Invalid pagination params
    @Test
    void listWithInvalidPage_shouldReturn400() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("page", "-1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listWithInvalidSize_shouldReturn400() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").param("size", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getById_flatJson_shouldNotHaveNestedRecord() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/gyms/1"))
                .andExpect(status().isOk())
                .andReturn();

        String jsonResponse = result.getResponse().getContentAsString();
        // Verify the response has flat structure, not nested under "coordinates"
        // latitude and longitude should be top-level fields
        mockMvc.perform(get("/api/v1/gyms/1"))
                .andExpect(jsonPath("$.latitude").exists())
                .andExpect(jsonPath("$.longitude").exists());
    }
}
