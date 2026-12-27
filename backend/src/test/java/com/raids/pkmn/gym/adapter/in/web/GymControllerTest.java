package com.raids.pkmn.gym.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.raids.pkmn.gym.application.CreateGymCommand;
import com.raids.pkmn.gym.application.GymWriteService;
import com.raids.pkmn.gym.domain.exception.GymDailyLimitExceededException;
import com.raids.pkmn.support.DatabaseCleanerExtension;
import com.raids.pkmn.support.SharedPostgres;

/**
 * Tests de integración de {@link GymController}: listado paginado con tope de
 * tamaño de página y parámetros de paginación inválidos
 * (change harden-pagination-and-exception-handling).
 */
@SpringBootTest(properties = {"pokemon.api.base-url=http://127.0.0.1:1", "pokemon.api.refresh-enabled=false"})
@AutoConfigureMockMvc
@ExtendWith(DatabaseCleanerExtension.class)
class GymControllerTest {

    /** PostgreSQL efímero compartido (misma imagen que el stack de desarrollo). */
    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", SharedPostgres.INSTANCE::getJdbcUrl);
        registry.add("spring.datasource.username", SharedPostgres.INSTANCE::getUsername);
        registry.add("spring.datasource.password", SharedPostgres.INSTANCE::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private tools.jackson.databind.ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private GymWriteService writeService;

    private static final RequestPostProcessor AUTHENTICATED =
            SecurityMockMvcRequestPostProcessors.user("test-user");

    /** Usuario con rol {@code ROLE_ADMIN} para las vías de moderación. */
    private static final RequestPostProcessor ADMIN =
            SecurityMockMvcRequestPostProcessors.user("admin1").roles("ADMIN");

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
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void listGymsWithNegativeSizeReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/gyms?size=-5").with(AUTHENTICATED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void listGymsWithZeroSizeReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/gyms?size=0").with(AUTHENTICATED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").exists());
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
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void listGymsWithOutOfRangeLatitudeReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/gyms?lat=95&lng=-73.83995&radiusKm=40")
                        .with(AUTHENTICATED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void listGymsWithIncompleteDistanceParamsReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/gyms?lat=7.06396").with(AUTHENTICATED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").exists());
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
                .andExpect(jsonPath("$.content[?(@.name=='Gym E2E')].status").value("PENDIENTE"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void myGymsCombinesSearchAndCityFilters() throws Exception {
        UUID created = seedGymForUser("test-user", "Gym Filtro", "Calle 99", "Bucaramanga");
        try {
            // El término con espacio se pasa por param (MockMvc no decodifica %20 en el string de la URL).
            mockMvc.perform(get("/api/v1/gyms/mine").param("search", "gym filtro").param("city", "Bucaramanga")
                            .with(AUTHENTICATED))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.content[0].name").value("Gym Filtro"));
            mockMvc.perform(get("/api/v1/gyms/mine").param("city", "OtraCiudad").with(AUTHENTICATED))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(0));
            mockMvc.perform(get("/api/v1/gyms/mine?search=noexiste").with(AUTHENTICATED))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(0));
        } finally {
            deleteGymsByIds(List.of(created));
        }
    }

    @Test
    void myGymsRejectsInvalidPagination() throws Exception {
        mockMvc.perform(get("/api/v1/gyms/mine?page=-1").with(AUTHENTICATED))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/gyms/mine?size=0").with(AUTHENTICATED))
                .andExpect(status().isBadRequest());
    }

    @Test
    void myGymsOnlyReturnsOwnGyms() throws Exception {
        UUID created = seedGymForUser("test-user", "Gym Mio", "Calle 1", "Bucaramanga");
        try {
            mockMvc.perform(get("/api/v1/gyms/mine?search=Gym Mio").with(AUTHENTICATED))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(1));
            mockMvc.perform(get("/api/v1/gyms/mine?search=Gym Mio")
                            .with(SecurityMockMvcRequestPostProcessors.user("otro-usuario")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(0));
        } finally {
            deleteGymsByIds(List.of(created));
        }
    }

    @Test
    void myCitiesReturnsOwnCitiesAndRequiresAuthentication() throws Exception {
        UUID created = seedGymForUser("test-user", "Gym Ciudades", "Calle 2", "Bucaramanga");
        try {
            mockMvc.perform(get("/api/v1/gyms/mine/cities").with(AUTHENTICATED))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$[?(@=='Bucaramanga')]").value("Bucaramanga"));
        } finally {
            deleteGymsByIds(List.of(created));
        }
        mockMvc.perform(get("/api/v1/gyms/mine/cities"))
                .andExpect(status().isUnauthorized());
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
        mockMvc.perform(get("/api/v1/me").with(SecurityMockMvcRequestPostProcessors.user("admin1").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin1"))
                .andExpect(jsonPath("$.roles").value(org.hamcrest.Matchers.contains("ADMIN")));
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
                        .with(SecurityMockMvcRequestPostProcessors.user("admin1").roles("ADMIN"))
                        .contentType("application/json")
                        .content("{\"status\":\"ACTIVO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVO"));
    }

    // --- Límite diario bajo concurrencia (change harden-creation-limits-concurrency) ---

    /**
     * Dos creaciones concurrentes del mismo usuario con 19 gimnasios ya
     * creados hoy: el límite de 20 no debe ser superable — exactamente una
     * creación tiene éxito y la otra se rechaza con
     * {@link GymDailyLimitExceededException}.
     */
    @Test
    void concurrentCreationsBySameUserDoNotExceedDailyLimit() throws Exception {
        // La clase no es transaccional: otros tests pudieron dejar gimnasios
        // de este usuario hoy, así que se siembra hasta completar 19 en total.
        List<UUID> seeded = seedGymsForUserUpToLimit("test-user", 19);
        List<UUID> created = new CopyOnWriteArrayList<>();
        List<Throwable> rejected = new CopyOnWriteArrayList<>();
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Runnable create = () -> {
                try {
                    barrier.await(10, TimeUnit.SECONDS);
                    created.add(writeService.create(new CreateGymCommand("Gym Conc",
                            "Calle Conc", "Barrancabermeja", 7.1, -73.1), "test-user").id());
                } catch (Throwable failure) {
                    rejected.add(failure);
                }
            };
            pool.submit(create);
            pool.submit(create);
            awaitTermination(pool);

            assertThat(created).hasSize(1);
            assertThat(rejected).hasSize(1);
            assertThat(rejected.getFirst()).isInstanceOf(GymDailyLimitExceededException.class);
        } finally {
            pool.shutdownNow();
            deleteGymsOf(List.of("test-user"), seeded, created);
        }
    }

    /**
     * Dos usuarios distintos con 19 gimnasios creados hoy cada uno: sus
     * creaciones concurrentes no se bloquean entre sí y ambas tienen éxito
     * (el límite es por usuario).
     */
    @Test
    void concurrentCreationsByDifferentUsersBothSucceed() throws Exception {
        List<UUID> seededFirst = seedGymsForUserUpToLimit("user-a", 19);
        List<UUID> seededSecond = seedGymsForUserUpToLimit("user-b", 19);
        List<UUID> created = new CopyOnWriteArrayList<>();
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Runnable createFirst = () -> runBarrieredGymCreation(barrier, "user-a", created);
            Runnable createSecond = () -> runBarrieredGymCreation(barrier, "user-b", created);
            pool.submit(createFirst);
            pool.submit(createSecond);
            awaitTermination(pool);

            assertThat(created).hasSize(2);
        } finally {
            pool.shutdownNow();
            deleteGymsOf(List.of("user-a", "user-b"),
                    java.util.stream.Stream.concat(seededFirst.stream(), seededSecond.stream()).toList(),
                    created);
        }
    }

    private List<UUID> seedGymsForUserUpToLimit(String username, int limit) {
        OffsetDateTime dayStart = java.time.LocalDate.now(java.time.ZoneId.of("America/Bogota"))
                .atStartOfDay(java.time.ZoneId.of("America/Bogota"))
                .toOffsetDateTime();
        Long existing = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM gym WHERE created_by = ? AND created_at >= ?",
                Long.class, username, dayStart);
        int count = (int) Math.max(0, limit - (existing == null ? 0 : existing));
        List<UUID> ids = new java.util.ArrayList<>();
        for (int index = 0; index < count; index++) {
            UUID id = UUID.randomUUID();
            jdbcTemplate.update(
                    "INSERT INTO gym (id, name, address, city, latitude, longitude, status, "
                            + "created_by, created_at) VALUES (?, ?, ?, 'Barrancabermeja', ?, ?, "
                            + "'PENDIENTE', ?, ?)",
                    id, "Gym Seed " + index, "Calle Seed " + index, 7.1 + index / 1000.0, -73.1,
                    username, OffsetDateTime.now());
            ids.add(id);
        }
        return ids;
    }

    private void runBarrieredGymCreation(CyclicBarrier barrier, String username, List<UUID> created) {
        try {
            barrier.await(10, TimeUnit.SECONDS);
            created.add(writeService.create(new CreateGymCommand("Gym Conc",
                    "Calle Conc", "Barrancabermeja", 7.1, -73.1), username).id());
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    private static void awaitTermination(ExecutorService pool) throws InterruptedException {
        pool.shutdown();
        if (!pool.awaitTermination(20, TimeUnit.SECONDS)) {
            pool.shutdownNow();
        }
    }

    private void deleteGymsOf(List<String> usernames, List<UUID> seeded, List<UUID> created) {
        List<UUID> ids = new java.util.ArrayList<>(seeded);
        ids.addAll(created);
        if (!ids.isEmpty()) {
            String placeholders = String.join(",", ids.stream().map(id -> "?").toList());
            jdbcTemplate.update("DELETE FROM gym WHERE id IN (" + placeholders + ")", ids.toArray());
        }
    }

    /**
     * Siembra un gimnasio {@code PENDIENTE} para {@code username} directamente
     * por JDBC (sin pasar por la API, que exige la cuota diaria) y devuelve su id.
     */
    private UUID seedGymForUser(String username, String name, String address, String city) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO gym (id, name, address, city, latitude, longitude, status, "
                        + "created_by, created_at) VALUES (?, ?, ?, ?, 7.1, -73.1, 'PENDIENTE', ?, ?)",
                id, name, address, city, username, OffsetDateTime.now());
        return id;
    }

    /** Borra los gimnasios con los ids dados. */
    private void deleteGymsByIds(List<UUID> ids) {
        if (!ids.isEmpty()) {
            String placeholders = String.join(",", ids.stream().map(id -> "?").toList());
            jdbcTemplate.update("DELETE FROM gym WHERE id IN (" + placeholders + ")", ids.toArray());
        }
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

    /**
     * Humo del limpiador de datos (change share-testcontainers-postgres-singleton):
     * una inserción por {@link JdbcTemplate} sin limpieza manual no queda residual
     * tras el {@code @AfterEach}; la tabla {@code gym} vuelve al catálogo sembrado.
     */
    @Test
    void gymInsertadoSinLimpiezaManualNoQuedaResidual() throws Exception {
        insertGym("Gym Residual", "Calle Residual", 7.06, -73.85);

        byte[] body = mockMvc.perform(
                        get("/api/v1/gyms?search=Gym Residual").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(contentNames(body)).containsExactly("Gym Residual");
        assertThat(totalElements(body)).isEqualTo(1);

        // Sin deleteSeededGym: el limpiador de datos borra la fila tras el test.
    }

    // --- vista de administración: filtros y paginación (change admin-gyms-filters-and-pagination) ---

    @Test
    void listForAdminReturnsPaginatedContent() throws Exception {
        mockMvc.perform(get("/api/v1/gyms/admin").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.pageNumber").value(0))
                .andExpect(jsonPath("$.pageSize").isNumber());
    }

    @Test
    void listForAdminFiltersByStatus() throws Exception {
        insertGym("Gym Admin Pending", "Calle Admin Pending", 7.11, -73.88, "Barrancabermeja", "PENDIENTE");
        insertGym("Gym Admin Inactive", "Calle Admin Inactive", 7.12, -73.89, "Barrancabermeja", "INACTIVO");

        byte[] pending = mockMvc.perform(get("/api/v1/gyms/admin?status=PENDIENTE&size=100").with(ADMIN))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        byte[] inactive = mockMvc.perform(get("/api/v1/gyms/admin?status=INACTIVO&size=100").with(ADMIN))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        // El filtro de estado solo devuelve gimnasios de ese estado: el sembrado
        // (todo ACTIVO) no se cuela en ninguna de las dos respuestas.
        assertThat(contentStatuses(pending)).containsOnly("PENDIENTE");
        assertThat(contentNames(pending)).contains("Gym Admin Pending");
        assertThat(contentStatuses(inactive)).containsOnly("INACTIVO");
        assertThat(contentNames(inactive)).contains("Gym Admin Inactive");

        deleteSeededGym("Gym Admin Pending", 7.11, -73.88);
        deleteSeededGym("Gym Admin Inactive", 7.12, -73.89);
    }

    @Test
    void listForAdminCombinesCitySearchAndStatus() throws Exception {
        insertGym("Gym Admin Combo", "Calle Admin Combo", 7.07, -73.84, "Barrancabermeja", "PENDIENTE");

        byte[] body = mockMvc.perform(get("/api/v1/gyms/admin")
                        .param("status", "PENDIENTE")
                        .param("city", "Barrancabermeja")
                        .param("search", "admin combo")
                        .with(ADMIN))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        assertThat(contentNames(body)).containsExactly("Gym Admin Combo");
        assertThat(totalElements(body)).isEqualTo(1);

        deleteSeededGym("Gym Admin Combo", 7.07, -73.84);
    }

    @Test
    void listForAdminWithoutStatusIncludesEveryStatus() throws Exception {
        insertGym("Gym Admin All", "Calle Admin All", 7.08, -73.86, "Bucaramanga", "PENDIENTE");

        byte[] body = mockMvc.perform(get("/api/v1/gyms/admin?size=100").with(ADMIN))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        assertThat(contentNames(body)).contains("Gym Admin All");

        deleteSeededGym("Gym Admin All", 7.08, -73.86);
    }

    @Test
    void listForAdminWithNegativePageReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/gyms/admin?page=-1").with(ADMIN))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void listForAdminWithZeroSizeReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/gyms/admin?size=0").with(ADMIN))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void listForAdminWithOversizedSizeIsClampedToMax() throws Exception {
        mockMvc.perform(get("/api/v1/gyms/admin?size=1000000").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageSize").value(100))
                .andExpect(jsonPath("$.content.length()").value(lessThanOrEqualTo(100)));
    }

    @Test
    void listForAdminRequiresAdminRole() throws Exception {
        mockMvc.perform(get("/api/v1/gyms/admin").with(AUTHENTICATED))
                .andExpect(status().isForbidden());
    }

    @Test
    void listAdminCitiesReturnsCitiesOfEveryStatus() throws Exception {
        insertGym("Gym Admin Cities", "Calle Admin Cities", 7.09, -73.87, "Ciudad Nueva", "PENDIENTE");

        mockMvc.perform(get("/api/v1/gyms/admin/cities").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").value(org.hamcrest.Matchers.hasItem("Ciudad Nueva")))
                .andExpect(jsonPath("$").value(org.hamcrest.Matchers.hasItem("Barrancabermeja")));

        deleteSeededGym("Gym Admin Cities", 7.09, -73.87);
    }

    @Test
    void listAdminCitiesForNonAdminReturnsForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/gyms/admin/cities").with(AUTHENTICATED))
                .andExpect(status().isForbidden());
    }

    @Test
    void getGymForAdminReturnsGymInAnyStatus() throws Exception {
        insertGym("Gym Admin By Id", "Calle Admin By Id", 7.13, -73.9,
                "Barrancabermeja", "PENDIENTE");

        // El gimnasio PENDIENTE no existe en el catálogo público: la vía admin
        // sí lo devuelve, que es lo que necesita el formulario de edición. Se
        // localiza su id por búsqueda admin para pedirlo por id.
        byte[] adminBody = mockMvc.perform(
                        get("/api/v1/gyms/admin?search=Gym Admin By Id").with(ADMIN))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        String id = objectMapper.readTree(adminBody).path("content").get(0).path("id").asText();

        mockMvc.perform(get("/api/v1/gyms/admin/" + id).with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Gym Admin By Id"))
                .andExpect(jsonPath("$.status").value("PENDIENTE"));

        deleteSeededGym("Gym Admin By Id", 7.13, -73.9);
    }

    @Test
    void getGymForAdminForNonAdminReturnsForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/gyms/admin/" + UUID.randomUUID()).with(AUTHENTICATED))
                .andExpect(status().isForbidden());
    }

    @Test
    void getGymForAdminWithUnknownIdReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/gyms/admin/" + UUID.randomUUID()).with(ADMIN))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").exists());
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

    private List<String> contentStatuses(byte[] body) throws Exception {
        var root = objectMapper.readTree(body);
        List<String> statuses = new java.util.ArrayList<>();
        root.path("content").forEach(node -> statuses.add(node.path("status").asText()));
        return statuses;
    }

    private void insertGym(String name, String address, double latitude, double longitude) {
        jdbcTemplate.update(
                "INSERT INTO gym (id, name, address, city, latitude, longitude, status) "
                        + "VALUES (?, ?, ?, 'Barrancabermeja', ?, ?, 'ACTIVO')",
                UUID.randomUUID(), name, address, latitude, longitude);
    }

    private void insertGym(String name, String address, double latitude, double longitude,
                           String city, String status) {
        jdbcTemplate.update(
                "INSERT INTO gym (id, name, address, city, latitude, longitude, status, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                UUID.randomUUID(), name, address, city, latitude, longitude, status, OffsetDateTime.now());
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
