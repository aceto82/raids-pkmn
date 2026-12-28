package com.raids.pkmn.raid.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import tools.jackson.databind.ObjectMapper;
import com.raids.pkmn.gym.adapter.out.persistence.GymJpaRepository;
import com.raids.pkmn.level.adapter.out.persistence.LevelJpaRepository;
import com.raids.pkmn.raid.domain.Raid;
import com.raids.pkmn.raid.adapter.out.persistence.RaidConfirmationJpaRepository;
import com.raids.pkmn.raid.adapter.out.persistence.RaidJpaRepository;
import com.raids.pkmn.raid.adapter.in.web.RaidResponse;
import com.raids.pkmn.raid.application.RaidCreateCommand;
import com.raids.pkmn.raid.application.RaidWriteService;
import com.raids.pkmn.raid.domain.exception.RaidLimitExceededException;
import com.raids.pkmn.support.DatabaseCleanerExtension;
import com.raids.pkmn.support.SharedPostgres;

/**
 * Tests de integración de {@link RaidController} contra un PostgreSQL efímero
 * (change add-raid-persistence-and-realtime, tasks 2.2, 2.3, 2.4, 3.1 y 3.2;
 * migrado a Testcontainers en add-testcontainers-and-ci): listado, publicación
 * validada, confirmaciones, borrado por el creador, autenticación y stream SSE.
 *
 * Flyway aplica las migraciones sobre la base del contenedor en cada arranque;
 * {@code @Transactional} revierte cada caso y el gimnasio y el nivel se toman
 * del catálogo sembrado por Flyway.
 */
@SpringBootTest(properties = {"pokemon.api.base-url=http://127.0.0.1:1", "pokemon.api.refresh-enabled=false"})
@AutoConfigureMockMvc
@Transactional
@ExtendWith(DatabaseCleanerExtension.class)
class RaidControllerTest {

    /** PostgreSQL efímero compartido (misma imagen que el stack de desarrollo). */
    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", SharedPostgres.INSTANCE::getJdbcUrl);
        registry.add("spring.datasource.username", SharedPostgres.INSTANCE::getUsername);
        registry.add("spring.datasource.password", SharedPostgres.INSTANCE::getPassword);
    }

    private static final RequestPostProcessor AUTHENTICATED =
            SecurityMockMvcRequestPostProcessors.user("test-user");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RaidWriteService writeService;

    @Autowired
    private RaidJpaRepository raidRepository;

    @Autowired
    private RaidConfirmationJpaRepository confirmationRepository;

    @Autowired
    private GymJpaRepository gymRepository;

    @Autowired
    private LevelJpaRepository levelRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private UUID gymId() {
        return gymRepository.findAll().get(0).getId();
    }

    /** Identificador de un nivel sembrado como activo por Flyway. */
    private UUID levelId() {
        return levelRepository.findByStatusOrderByOrderAsc("A").stream()
                .findFirst()
                .map(level -> level.getId())
                .orElseThrow(() -> new IllegalStateException(
                        "El seed de Flyway debe contener al menos un nivel activo"));
    }

    /**
     * Identificador de un nivel sembrado como inactivo por Flyway (change
     * align-level-directory-with-read-service): debe tratarse como inexistente
     * al crear una raid.
     */
    private UUID inactiveLevelId() {
        return levelRepository.findByStatusOrderByOrderAsc("I").stream()
                .findFirst()
                .map(level -> level.getId())
                .orElseThrow(() -> new IllegalStateException(
                        "El seed de Flyway debe contener al menos un nivel inactivo"));
    }

    private RaidCreateRequest validRequest(OffsetDateTime raidTime) {
        return new RaidCreateRequest(gymId(), 150, "Mewtwo", List.of("psychic", "fighting"),
                false, true, levelId(), "yellow", false, 1, 2, raidTime);
    }

    private RaidCreateRequest validRequestWithLevel(UUID levelId, OffsetDateTime raidTime) {
        return new RaidCreateRequest(gymId(), 150, "Mewtwo", List.of("psychic", "fighting"),
                false, true, levelId, "yellow", false, 1, 2, raidTime);
    }

    private String json(Object body) throws Exception {
        return objectMapper.writeValueAsString(body);
    }

    private Raid saveRaidDirectly(OffsetDateTime raidTime, String createdBy) {
        return raidRepository.save(new Raid(UUID.randomUUID(), gymId(), createdBy, 150, "Mewtwo",
                List.of("psychic", "fighting"), false, true, levelId(), "yellow", false, 1, 2,
                raidTime, OffsetDateTime.now()));
    }

    // --- Listado (2.2) ---

    @Test
    void listUnauthenticatedReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/raids"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listActiveReturnsCreatedRaidsWithGymLevelAndCounts() throws Exception {
        RaidResponse created = RaidResponseAssembler.toResponse(writeService.create(toCommand(validRequest(OffsetDateTime.now().plusHours(1))), "owner"));

        byte[] body = mockMvc.perform(get("/api/v1/raids").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        // La respuesta es una página paginada: se localiza la raid creada por su
        // id dentro del contenido en vez de asumir que contiene una sola raid.
        @SuppressWarnings("unchecked")
        Map<String, Object> page = objectMapper.readValue(body, Map.class);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> raids =
                (List<Map<String, Object>>) (List<?>) page.get("content");
        Map<String, Object> raid = raids.stream()
                .filter(item -> created.id().toString().equals(String.valueOf(item.get("id"))))
                .findFirst()
                .orElseThrow(() -> new AssertionError("La raid creada no aparece en el listado"));

        assertThat(raid.get("bossName")).isEqualTo("Mewtwo");
        assertThat(raid.get("gym")).isNotNull();
        assertThat(raid.get("level")).isNotNull();
        assertThat(raid.get("confirmedCount")).isEqualTo(2);
        assertThat(raid.get("confirmedByMe")).isEqualTo(false);
        assertThat(raid.get("createdBy")).isEqualTo("owner");
        assertThat(raid.get("canDelete")).isEqualTo(false);
    }

    /**
     * Detalle público sin sesión (change add-public-raid-share-view, task 1.2):
     * 200 con los indicadores del usuario actual en falso aunque la raid exista.
     */
    @Test
    void getPublicByIdReturnsRaidWithoutSession() throws Exception {
        Raid raid = saveRaidDirectly(OffsetDateTime.now().plusMinutes(10), "owner");

        byte[] body = mockMvc.perform(get("/api/v1/raids/{id}", raid.getId()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        Map<String, Object> detail = objectMapper.readValue(body, Map.class);
        assertThat(detail.get("id")).isEqualTo(raid.getId().toString());
        assertThat(detail.get("bossName")).isEqualTo("Mewtwo");
        assertThat(detail.get("gym")).isNotNull();
        assertThat(detail.get("level")).isNotNull();
        assertThat(detail.get("confirmedCount")).isEqualTo(2);
        assertThat(detail.get("confirmedByMe")).isEqualTo(false);
        assertThat(detail.get("canDelete")).isEqualTo(false);
    }

    /** El detalle público de una raid inactiva o inexistente responde 404. */
    @Test
    void getPublicByIdOfInactiveOrMissingRaidReturnsNotFound() throws Exception {
        Raid expired = saveRaidDirectly(OffsetDateTime.now().minusMinutes(40), "owner");

        mockMvc.perform(get("/api/v1/raids/{id}", expired.getId()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/raids/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void listActiveWithCityReturnsOnlyRaidsOfThatCity() throws Exception {
        RaidResponse created = RaidResponseAssembler.toResponse(writeService.create(toCommand(validRequest(OffsetDateTime.now().plusHours(1))), "owner"));

        byte[] body = mockMvc.perform(get("/api/v1/raids").param("city", "Barrancabermeja").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        @SuppressWarnings("unchecked")
        Map<String, Object> page = objectMapper.readValue(body, Map.class);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> raids =
                (List<Map<String, Object>>) (List<?>) page.get("content");
        assertThat(raids).anySatisfy(raid -> assertThat(raid.get("id")).isEqualTo(created.id().toString()));
    }

    @Test
    void listActiveWithCityWithoutGymsReturnsEmptyPage() throws Exception {
        byte[] body = mockMvc.perform(get("/api/v1/raids").param("city", "Ciudad Fantasma").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        @SuppressWarnings("unchecked")
        Map<String, Object> page = objectMapper.readValue(body, Map.class);
        assertThat(page.get("content")).asList().isEmpty();
        assertThat(page.get("totalElements")).isEqualTo(0);
    }

    @Test
    void listActiveCapsPageSizeAtSharedMaximum() throws Exception {
        byte[] body = mockMvc.perform(get("/api/v1/raids").param("size", "1000").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        @SuppressWarnings("unchecked")
        Map<String, Object> page = objectMapper.readValue(body, Map.class);

        assertThat(page.get("pageSize")).isEqualTo(100);
    }

    @Test
    void listActiveRejectsNegativePageParameter() throws Exception {
        mockMvc.perform(get("/api/v1/raids").param("page", "-1").with(AUTHENTICATED))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listActiveRejectsZeroSizeParameter() throws Exception {
        mockMvc.perform(get("/api/v1/raids").param("size", "0").with(AUTHENTICATED))
                .andExpect(status().isBadRequest());
    }

    // --- Publicación validada (2.2) ---

    @Test
    void createWithValidScheduleReturnsCreated() throws Exception {
        mockMvc.perform(post("/api/v1/raids").with(AUTHENTICATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(validRequest(OffsetDateTime.now().plusHours(1)))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.confirmedCount").value(2))
                .andExpect(jsonPath("$.confirmedByMe").value(false))
                .andExpect(jsonPath("$.createdBy").value("test-user"))
                .andExpect(jsonPath("$.canDelete").value(true));
    }

    @Test
    void createWithPastTimeReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/raids").with(AUTHENTICATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(validRequest(OffsetDateTime.now().minusMinutes(5)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void createWithTimeMoreThanThreeHoursAheadReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/raids").with(AUTHENTICATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(validRequest(OffsetDateTime.now().plusHours(4)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void createWithUnknownGymReturnsBadRequest() throws Exception {
        RaidCreateRequest request = new RaidCreateRequest(UUID.randomUUID(), 150, "Mewtwo",
                List.of("psychic"), false, false, levelId(), "yellow", false, 1, 2,
                OffsetDateTime.now().plusHours(1));
        mockMvc.perform(post("/api/v1/raids").with(AUTHENTICATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("gimnasio")));
    }

    @Test
    void createWithUnknownLevelReturnsBadRequest() throws Exception {
        RaidCreateRequest request = new RaidCreateRequest(gymId(), 150, "Mewtwo",
                List.of("psychic"), false, false, UUID.randomUUID(), "yellow", false, 1, 2,
                OffsetDateTime.now().plusHours(1));
        mockMvc.perform(post("/api/v1/raids").with(AUTHENTICATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("nivel")));
    }

    @Test
    void createWithInactiveLevelReturnsBadRequestAndDoesNotPersist() throws Exception {
        RaidCreateRequest request = validRequestWithLevel(
                inactiveLevelId(), OffsetDateTime.now().plusHours(1));

        mockMvc.perform(post("/api/v1/raids").with(AUTHENTICATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("nivel")));

        assertThat(raidRepository.findAll()).isEmpty();
    }

    @Test
    void createWithActiveLevelReturnsCreated() throws Exception {
        RaidCreateRequest request = validRequestWithLevel(
                levelId(), OffsetDateTime.now().plusHours(1));

        mockMvc.perform(post("/api/v1/raids").with(AUTHENTICATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.level.id").value(levelId().toString()));
    }

    @Test
    void createUnauthenticatedReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/v1/raids")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(validRequest(OffsetDateTime.now().plusHours(1)))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createRejectsWithConflictWhenUserReachesTheActiveRaidLimit() throws Exception {
        // 19 raids activas sembradas directamente para el usuario autenticado.
        OffsetDateTime raidTime = OffsetDateTime.now().plusHours(1);
        for (int minute = 0; minute < 19; minute++) {
            saveRaidDirectly(raidTime.plusMinutes(minute), "test-user");
        }

        // La vigésima raid activa se crea con éxito.
        byte[] createdBody = mockMvc.perform(post("/api/v1/raids").with(AUTHENTICATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(validRequest(raidTime.plusMinutes(30)))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsByteArray();
        @SuppressWarnings("unchecked")
        Map<String, Object> created = objectMapper.readValue(createdBody, Map.class);
        String createdId = String.valueOf(created.get("id"));

        // La vigésima primera se rechaza con 409 y un mensaje descriptivo.
        mockMvc.perform(post("/api/v1/raids").with(AUTHENTICATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(validRequest(raidTime.plusMinutes(40)))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").isNotEmpty());

        // Tras eliminar una raid propia se libera plaza y la nueva se crea.
        mockMvc.perform(delete("/api/v1/raids/" + createdId).with(AUTHENTICATED))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/v1/raids").with(AUTHENTICATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(validRequest(raidTime.plusMinutes(50)))))
                .andExpect(status().isCreated());
    }

    // --- Límite de raids activas bajo concurrencia (change harden-creation-limits-concurrency) ---

    /**
     * Dos creaciones concurrentes del mismo usuario con 19 raids activas: el
     * límite de 20 no debe ser superable — exactamente una creación tiene
     * éxito y la otra se rechaza con {@link RaidLimitExceededException}.
     *
     * Corre fuera de la transacción del test (cada llamada al servicio commitea
     * en su propia transacción); las raids sembradas y creadas se limpian al
     * final, de modo que no deja residuos.
     */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentCreationsBySameUserDoNotExceedActiveRaidLimit() throws Exception {
        List<UUID> seeded = seedRaidsForUser("test-user", 19);

        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<UUID> created = new java.util.concurrent.CopyOnWriteArrayList<>();
        List<Throwable> rejected = new java.util.concurrent.CopyOnWriteArrayList<>();
        try {
            Runnable create = () -> {
                try {
                    barrier.await(10, TimeUnit.SECONDS);
                    RaidResponse response = RaidResponseAssembler.toResponse(
                            writeService.create(toCommand(validRequest(OffsetDateTime.now().plusHours(1))),
                                    "test-user"));
                    created.add(response.id());
                } catch (Throwable failure) {
                    rejected.add(failure);
                }
            };
            pool.submit(create);
            pool.submit(create);
            // Espera a que ambas peticiones terminen (éxito o rechazo).
            awaitQuiescence(pool, 2);

            assertThat(created).hasSize(1);
            assertThat(rejected).hasSize(1);
            assertThat(rejected.getFirst()).isInstanceOf(RaidLimitExceededException.class);
        } finally {
            pool.shutdownNow();
            TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
            transactionTemplate.executeWithoutResult(status -> {
                Stream.concat(seeded.stream(), created.stream()).forEach(raidRepository::deleteById);
            });
        }
    }

    /**
     * Dos usuarios distintos con 19 raids activas cada uno: sus creaciones
     * concurrentes no se bloquean entre sí y ambas tienen éxito (el límite es
     * por usuario).
     */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentCreationsByDifferentUsersBothSucceed() throws Exception {
        List<UUID> seededFirst = seedRaidsForUser("user-a", 19);
        List<UUID> seededSecond = seedRaidsForUser("user-b", 19);

        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<UUID> created = new java.util.concurrent.CopyOnWriteArrayList<>();
        try {
            Runnable createFirst = () -> runBarrieredCreation(pool, barrier, "user-a", created);
            Runnable createSecond = () -> runBarrieredCreation(pool, barrier, "user-b", created);
            pool.submit(createFirst);
            pool.submit(createSecond);
            awaitQuiescence(pool, 2);

            assertThat(created).hasSize(2);
        } finally {
            pool.shutdownNow();
            TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
            transactionTemplate.executeWithoutResult(status -> {
                Stream.concat(Stream.concat(seededFirst.stream(), seededSecond.stream()), created.stream())
                        .forEach(raidRepository::deleteById);
            });
        }
    }

    private List<UUID> seedRaidsForUser(String username, int count) {
        List<UUID> ids = new java.util.ArrayList<>();
        OffsetDateTime raidTime = OffsetDateTime.now().plusHours(1);
        for (int minute = 0; minute < count; minute++) {
            ids.add(saveRaidDirectly(raidTime.plusMinutes(minute), username).getId());
        }
        return ids;
    }

    private void runBarrieredCreation(ExecutorService pool, CyclicBarrier barrier,
                                      String username, List<UUID> created) {
        try {
            barrier.await(10, TimeUnit.SECONDS);
            RaidResponse response = RaidResponseAssembler.toResponse(
                    writeService.create(toCommand(validRequest(OffsetDateTime.now().plusHours(1))), username));
            created.add(response.id());
        } catch (Exception failure) {
            throw new IllegalStateException(failure);
        }
    }

    private static void awaitQuiescence(ExecutorService pool, int tasks) throws InterruptedException {
        // shutdownNow() interrumpe las tareas vivas; basta esperar a que el
        // pool termine tras el shutdown para que el test no lea listas parciales.
        pool.shutdown();
        if (!pool.awaitTermination(20, TimeUnit.SECONDS)) {
            pool.shutdownNow();
        }
    }

    // --- Confirmación por usuario (2.3) ---

    @Test
    void confirmActiveRaidIncrementsCount() throws Exception {
        Raid raid = saveRaidDirectly(OffsetDateTime.now().plusHours(1), "owner");

        mockMvc.perform(post("/api/v1/raids/{id}/confirm", raid.getId()).with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmedCount").value(3))
                .andExpect(jsonPath("$.confirmedByMe").value(true));
    }

    @Test
    void confirmTwiceDoesNotDoubleCount() throws Exception {
        Raid raid = saveRaidDirectly(OffsetDateTime.now().plusHours(1), "owner");

        mockMvc.perform(post("/api/v1/raids/{id}/confirm", raid.getId()).with(AUTHENTICATED))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/raids/{id}/confirm", raid.getId()).with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmedCount").value(3));
    }

    /**
     * Race condition B4 (change fix-confirm-race-condition): dos confirmaciones
     * concurrentes del mismo usuario (dos dispositivos) deben tener ambas éxito —
     * 200 equivalente a nivel de servicio—, incrementar el conteo una sola vez y
     * dejar una única fila de confirmación. Con el check-then-act anterior
     * (exists + save), el segundo INSERT violaba la PK compuesta y devolvía 500;
     * con {@code ON CONFLICT DO NOTHING} las dos transacciones convergen: una
     * inserta y la otra ve su conflicto absorbido.
     *
     * Corre fuera de la transacción del test (cada llamada al servicio commitea
     * en su propia transacción, comportamiento de producción); la raid y las filas
     * commiteadas por los hilos se limpian al final, de modo que no deja residuos.
     */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentConfirmationsBySameUserBothSucceedWithoutDoubleCount() throws Exception {
        Raid raid = saveRaidDirectly(OffsetDateTime.now().plusHours(1), "owner");

        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<RaidResponse> first = pool.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                return RaidResponseAssembler.toResponse(writeService.confirm(raid.getId(), "test-user"));
            });
            Future<RaidResponse> second = pool.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                return RaidResponseAssembler.toResponse(writeService.confirm(raid.getId(), "test-user"));
            });

            // Ambas confirmaciones tienen éxito (ninguna revienta con 500) y el
            // conteo incrementa una sola vez: initial 2 + 1 confirmación.
            RaidResponse firstResponse = first.get(15, TimeUnit.SECONDS);
            RaidResponse secondResponse = second.get(15, TimeUnit.SECONDS);
            assertThat(firstResponse.confirmedCount()).isEqualTo(3);
            assertThat(secondResponse.confirmedCount()).isEqualTo(3);
            assertThat(firstResponse.confirmedByMe()).isTrue();
            assertThat(secondResponse.confirmedByMe()).isTrue();

            // La BD conserva una única fila de confirmación para el usuario.
            assertThat(confirmationRepository.findByRaidIdInAndUsername(List.of(raid.getId()), "test-user"))
                    .hasSize(1);
        } finally {
            pool.shutdownNow();
            // Los hilos commitearon: la limpieza manual no la cubre el rollback del
            // test. Corre en una transacción propia explícita (mismo patrón que
            // rolledBackCreateDoesNotBroadcastEvent): el método del test está en
            // NOT_SUPPORTED y las queries derivadas de borrado la necesitan.
            TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
            transactionTemplate.executeWithoutResult(status -> {
                confirmationRepository.deleteByRaidId(raid.getId());
                raidRepository.deleteById(raid.getId());
            });
        }
    }

    @Test
    void unconfirmDecrementsCount() throws Exception {
        Raid raid = saveRaidDirectly(OffsetDateTime.now().plusHours(1), "owner");

        mockMvc.perform(post("/api/v1/raids/{id}/confirm", raid.getId()).with(AUTHENTICATED))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/raids/{id}/confirm", raid.getId()).with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmedCount").value(2))
                .andExpect(jsonPath("$.confirmedByMe").value(false));
    }

    @Test
    void confirmMissingRaidReturnsNotFound() throws Exception {
        mockMvc.perform(post("/api/v1/raids/{id}/confirm", UUID.randomUUID()).with(AUTHENTICATED))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void confirmInactiveRaidReturnsNotFound() throws Exception {
        Raid inactive = saveRaidDirectly(OffsetDateTime.now().minusMinutes(25), "owner");

        mockMvc.perform(post("/api/v1/raids/{id}/confirm", inactive.getId()).with(AUTHENTICATED))
                .andExpect(status().isNotFound());
    }

    // --- Borrado por el creador (2.4) ---

    @Test
    void deleteByOwnerReturnsNoContentAndRemovesRaid() throws Exception {
        Raid raid = saveRaidDirectly(OffsetDateTime.now().plusHours(1), "test-user");

        mockMvc.perform(delete("/api/v1/raids/{id}", raid.getId()).with(AUTHENTICATED))
                .andExpect(status().isNoContent());

        assertThat(raidRepository.findById(raid.getId())).isEmpty();
    }

    @Test
    void deleteByNonOwnerReturnsForbidden() throws Exception {
        Raid raid = saveRaidDirectly(OffsetDateTime.now().plusHours(1), "owner");
        RequestPostProcessor otherUser = SecurityMockMvcRequestPostProcessors.user("other-user");

        mockMvc.perform(delete("/api/v1/raids/{id}", raid.getId()).with(otherUser))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail", containsString("Solo el creador")));

        assertThat(raidRepository.findById(raid.getId())).isPresent();
    }

    @Test
    void deleteMissingRaidReturnsNotFound() throws Exception {
        mockMvc.perform(delete("/api/v1/raids/{id}", UUID.randomUUID()).with(AUTHENTICATED))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteUnauthenticatedReturnsUnauthorized() throws Exception {
        Raid raid = saveRaidDirectly(OffsetDateTime.now().plusHours(1), "owner");

        mockMvc.perform(delete("/api/v1/raids/{id}", raid.getId()))
                .andExpect(status().isUnauthorized());
    }

    // --- Stream SSE (3.1 y 3.2) ---

    @Test
    void streamUnauthenticatedReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/raids/stream"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void streamAuthenticatedStartsAsyncEventStream() throws Exception {
        mockMvc.perform(get("/api/v1/raids/stream").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted());
    }

    /**
     * Se ejecuta fuera de la transacción del test (change fix-sse-events-after-commit):
     * la difusión de eventos es post-commit y una transacción de test que se revierte
     * nunca commitea, así que no vería ningún evento. Cada llamada al servicio
     * commitea en su propia transacción (comportamiento de producción); el test
     * elimina la raid al final, de modo que no deja residuos.
     */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void connectedClientReceivesCreateConfirmAndDeleteEvents() throws Exception {
        // Cliente conectado al stream antes de operar.
        MvcResult stream = mockMvc.perform(get("/api/v1/raids/stream").with(AUTHENTICATED))
                .andExpect(request().asyncStarted())
                .andReturn();

        RaidResponse created = RaidResponseAssembler.toResponse(writeService.create(toCommand(validRequest(OffsetDateTime.now().plusHours(1))), "owner"));
        RaidResponseAssembler.toResponse(writeService.confirm(created.id(), "test-user"));
        RaidResponseAssembler.toResponse(writeService.unconfirm(created.id(), "test-user"));
        writeService.delete(created.id(), "owner");

        // La difusión es asíncrona (escritor en thread virtual por suscriptor):
        // RaidControllerTest no tiene acceso al emitter del registro, así que se
        // espera a que el writer entregue el contenido al response del stream con
        // un deadline.
        awaitStreamContent(stream, "raid_deleted");
        String content = stream.getResponse().getContentAsString();
        assertThat(content).contains("raid_created");
        assertThat(content).contains("raid_attendance_changed");
        assertThat(content).contains("raid_deleted");
        assertThat(content).contains(created.id().toString());
    }

    /**
     * Espera activa (deadline) hasta que el stream async acumule el texto dado.
     * El contenido se acumula en el emitter en cuanto el writer lo envía, sin
     * necesidad de completar la respuesta.
     */
    private static void awaitStreamContent(MvcResult stream, String expected) throws Exception {
        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            String content = stream.getResponse().getContentAsString();
            if (content.contains(expected)) {
                return;
            }
            Thread.sleep(50);
        }
    }

    /**
     * Test de regresión del evento fantasma (hallazgo B3, change
     * fix-sse-events-after-commit): una operación que termina en rollback no debe
     * dejar evento alguno en los clientes conectados. Con la difusión intra-accional
     * (código previo al arreglo) este test falla: {@code raid_created} se entregaba
     * antes de que la transacción se revirtiera.
     *
     * La transacción del {@link TransactionTemplate} es real (el método corre fuera
     * de la transacción del test): {@code create} se ejecuta y publica su evento,
     * y el fallo posterior revierte el commit — el listener AFTER_COMMIT no llega a
     * dispararse.
     */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void rolledBackCreateDoesNotBroadcastEvent() throws Exception {
        // Cliente conectado al stream antes de operar.
        MvcResult stream = mockMvc.perform(get("/api/v1/raids/stream").with(AUTHENTICATED))
                .andExpect(request().asyncStarted())
                .andReturn();

        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
            RaidResponseAssembler.toResponse(writeService.create(toCommand(validRequest(OffsetDateTime.now().plusHours(1))), "owner"));
            throw new IllegalStateException("fallo forzado para revocar la transacción");
        })).isInstanceOf(IllegalStateException.class);

        String content = stream.getResponse().getContentAsString();
        assertThat(content).doesNotContain("raid_created");
    }

    // --- filtro de cercanía (change add-geolocation-distance-filter) ---

    private com.raids.pkmn.gym.domain.Gym firstGym() {
        return gymRepository.findAll().get(0);
    }

    @Test
    void listActiveWithDistanceFilterReturnsRaidsWithDistanceKmSortedByProximity() throws Exception {
        var gym = firstGym();
        RaidResponse created = RaidResponseAssembler.toResponse(writeService.create(
                toCommand(validRequest(OffsetDateTime.now().plusHours(1))), "owner"));

        mockMvc.perform(get("/api/v1/raids?lat=" + gym.getLatitude()
                        + "&lng=" + gym.getLongitude() + "&radiusKm=10")
                        .with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(created.id().toString()))
                .andExpect(jsonPath("$.content[0].distanceKm").value(0.0));
    }

    @Test
    void listActiveWithDistanceFilterFarFromAnyGymReturnsEmptyPage() throws Exception {
        saveRaidDirectly(OffsetDateTime.now().plusHours(1), "owner");

        // Punto en el océano Pacífico: ningún gimnasio sembrado queda a 10 km.
        mockMvc.perform(get("/api/v1/raids?lat=0&lng=-140&radiusKm=10")
                        .with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void listActiveWithDisallowedRadiusReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/raids?lat=7.06396&lng=-73.83995&radiusKm=30")
                        .with(AUTHENTICATED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void listActiveWithOutOfRangeLatitudeReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/raids?lat=95&lng=-73.83995&radiusKm=40")
                        .with(AUTHENTICATED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void listActiveWithIncompleteDistanceParamsReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/raids?lat=7.06396").with(AUTHENTICATED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void listActiveWithoutDistanceFilterOmitsDistanceKm() throws Exception {
        saveRaidDirectly(OffsetDateTime.now().plusHours(1), "owner");

        mockMvc.perform(get("/api/v1/raids").with(AUTHENTICATED))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].distanceKm").doesNotExist());
    }

    /**
     * Humo del limpiador de datos (change share-testcontainers-postgres-singleton):
     * una escritura fuera de transacción (como los métodos {@code NOT_SUPPORTED}
     * concurrentes del test) no queda residual tras el {@code @AfterEach}; la tabla
     * {@code raid} vuelve a estar vacía y {@code gym} al catálogo sembrado.
     */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void raidEscritaFueraDeTransaccionNoQuedaResidual() throws Exception {
        saveRaidDirectly(OffsetDateTime.now().plusHours(1), "owner");

        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM raid", Integer.class)).isEqualTo(1);
        // Sin rollback: el limpiador de datos borra la raid tras el test.
    }

    private RaidCreateCommand toCommand(RaidCreateRequest request) {
        return new RaidCreateCommand(
                request.gymId(), request.bossId(), request.bossName(), request.bossTypes(),
                request.bossShiny(), request.bossDark(), request.levelId(), request.gymColor(),
                request.weatherBoosted(), request.round(), request.initialConfirmed(), request.raidTime());
    }
}
