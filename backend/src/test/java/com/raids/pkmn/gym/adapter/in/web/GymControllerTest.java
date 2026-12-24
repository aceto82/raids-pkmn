package com.raids.pkmn.gym.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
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

    @Autowired
    private tools.jackson.databind.ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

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
                .andExpect(jsonPath("$").value(org.hamcrest.Matchers.hasItem("Barrancabermeja")));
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

    // --- filtro de cercanía (change add-geolocation-distance-filter) ---

    @Test
    void listGymsWithDistanceFilterReturnsNearbySortedByProximityWithDistanceKm() throws Exception {
        // Punto sobre el gimnasio sembrado "A M D I S" (7.06396, -73.83995).
        byte[] body = mockMvc.perform(get("/api/v1/gyms?lat=7.06396&lng=-73.83995&radiusKm=10")
                        .with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].distanceKm").value(0.0))
                .andReturn().getResponse().getContentAsByteArray();

        var distances = distanceValues(body);
        assertThat(distances).isNotEmpty();
        assertThat(distances).allSatisfy(distance -> assertThat(distance).isLessThanOrEqualTo(10.0));
        assertThat(distances).isSorted();
    }

    @Test
    void listGymsWithDistanceFilterOutsideCatalogReturnsEmptyPage() throws Exception {
        // Punto en el océano Pacífico, lejos de todo gimnasio sembrado.
        mockMvc.perform(get("/api/v1/gyms?lat=0&lng=-140&radiusKm=10")
                        .with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void listGymsWithDisallowedRadiusReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/gyms?lat=7.06396&lng=-73.83995&radiusKm=30")
                        .with(AUTHENTICATED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void listGymsWithOutOfRangeLatitudeReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/gyms?lat=95&lng=-73.83995&radiusKm=40")
                        .with(AUTHENTICATED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void listGymsWithIncompleteDistanceParamsReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/gyms?lat=7.06396").with(AUTHENTICATED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void listGymsWithoutDistanceFilterOmitsDistanceKm() throws Exception {
        mockMvc.perform(get("/api/v1/gyms").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].distanceKm").doesNotExist());
    }

    @Test
    void createGymReturnsCreatedPendingAndAppearsInMine() throws Exception {
        mockMvc.perform(post("/api/v1/gyms").with(AUTHENTICATED)
                        .contentType("application/json")
                        .content("{\"name\":\"Gym E2E\",\"address\":\"Calle 1\",\"city\":\"Barrancabermeja\",\"latitude\":7.1,\"longitude\":-73.1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDIENTE"))
                .andExpect(jsonPath("$.createdBy").value("test-user"));

        mockMvc.perform(get("/api/v1/gyms/mine").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name=='Gym E2E')].status").value("PENDIENTE"));
    }

    @Test
    void createGymWithInvalidBodyReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/gyms").with(AUTHENTICATED)
                        .contentType("application/json")
                        .content("{\"name\":\"\",\"address\":\"Calle 1\",\"city\":\"Barrancabermeja\",\"latitude\":95,\"longitude\":-73.1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void changeStatusAsNonAdminReturnsForbidden() throws Exception {
        var created = mockMvc.perform(post("/api/v1/gyms").with(AUTHENTICATED)
                        .contentType("application/json")
                        .content("{\"name\":\"Gym Mod\",\"address\":\"Calle 2\",\"city\":\"Barrancabermeja\",\"latitude\":7.1,\"longitude\":-73.1}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id = objectMapper.readTree(created).path("id").asText();

        mockMvc.perform(put("/api/v1/gyms/" + id + "/status").with(AUTHENTICATED)
                        .contentType("application/json")
                        .content("{\"status\":\"ACTIVO\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void meReturnsUsernameAndRoles() throws Exception {
        mockMvc.perform(get("/api/v1/me").with(SecurityMockMvcRequestPostProcessors.user("admin1").roles("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin1"))
                .andExpect(jsonPath("$.roles").value(org.hamcrest.Matchers.contains("admin")));
    }

    @Test
    void changeStatusAsAdminReturnsUpdatedStatus() throws Exception {
        var created = mockMvc.perform(post("/api/v1/gyms").with(AUTHENTICATED)
                        .contentType("application/json")
                        .content("{\"name\":\"Gym Admin\",\"address\":\"Calle 3\",\"city\":\"Barrancabermeja\",\"latitude\":7.1,\"longitude\":-73.1}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id = objectMapper.readTree(created).path("id").asText();

        mockMvc.perform(put("/api/v1/gyms/" + id + "/status")
                        .with(SecurityMockMvcRequestPostProcessors.user("admin1").roles("admin"))
                        .contentType("application/json")
                        .content("{\"status\":\"ACTIVO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVO"));
    }

    // --- búsqueda de texto: comodines como literales (change escape-gym-search-wildcards) ---

    @Test
    void searchTreatsWildcardAsLiteralInGeneralList() throws Exception {
        insertGym("Gym %", "Calle % 1", 7.06396, -73.83995);
        insertGym("Gym AxB", "Calle 2", 7.06396, -73.83995);

        // "search=%" no devuelve todo: solo el gimnasio con % literal en nombre/dirección.
        byte[] searchPercent = mockMvc.perform(get("/api/v1/gyms?search=%").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(contentNames(searchPercent)).containsExactly("Gym %");

        // "a_b" es literal: no casa "Gym AxB".
        byte[] searchUnderscore = mockMvc.perform(get("/api/v1/gyms?search=a_b").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(contentNames(searchUnderscore)).isEmpty();

        deleteSeededGym("Gym %", 7.06396, -73.83995);
        deleteSeededGym("Gym AxB", 7.06396, -73.83995);
    }

    @Test
    void searchTreatsWildcardAsLiteralWithinRadius() throws Exception {
        insertGym("Gym 100%", "Calle 100", 7.06396, -73.83995);

        byte[] body = mockMvc.perform(
                        get("/api/v1/gyms?lat=7.06396&lng=-73.83995&radiusKm=10&search=100%")
                                .with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        assertThat(contentNames(body)).containsExactly("Gym 100%");
        assertThat(totalElements(body)).isEqualTo(1);

        deleteSeededGym("Gym 100%", 7.06396, -73.83995);
    }

    private List<String> contentNames(byte[] body) throws Exception {
        var root = objectMapper.readTree(body);
        List<String> names = new java.util.ArrayList<>();
        root.path("content").forEach(node -> names.add(node.path("name").asText()));
        return names;
    }

    private long totalElements(byte[] body) throws Exception {
        return objectMapper.readTree(body).path("totalElements").asLong();
    }

    private void insertGym(String name, String address, double latitude, double longitude) {
        jdbcTemplate.update(
                "INSERT INTO gym (id, name, address, city, latitude, longitude, status) "
                        + "VALUES (?, ?, ?, 'Barrancabermeja', ?, ?, 'ACTIVO')",
                UUID.randomUUID(), name, address, latitude, longitude);
    }

    private void deleteSeededGym(String name, double latitude, double longitude) {
        jdbcTemplate.update(
                "DELETE FROM gym WHERE name = ? AND latitude = ? AND longitude = ?",
                name, latitude, longitude);
    }

    private List<Double> distanceValues(byte[] body) throws Exception {
        var root = objectMapper.readTree(body);
        List<Double> distances = new java.util.ArrayList<>();
        root.path("content").forEach(node -> distances.add(node.path("distanceKm").asDouble()));
        return distances;
    }
}
