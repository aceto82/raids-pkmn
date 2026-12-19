package com.raids.pkmn.raid.service;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.raids.pkmn.gym.model.GpsCoordinates;
import com.raids.pkmn.gym.response.GymResponse;
import com.raids.pkmn.level.response.LevelResponse;
import com.raids.pkmn.raid.entity.Raid;
import com.raids.pkmn.raid.entity.RaidConfirmation;
import com.raids.pkmn.raid.exception.InvalidRaidScheduleException;
import com.raids.pkmn.raid.exception.RaidLimitExceededException;
import com.raids.pkmn.raid.exception.RaidNotFoundException;
import com.raids.pkmn.raid.exception.UnknownGymException;
import com.raids.pkmn.raid.exception.UnknownLevelException;
import com.raids.pkmn.raid.port.GymDirectory;
import com.raids.pkmn.raid.port.GymView;
import com.raids.pkmn.raid.port.LevelDirectory;
import com.raids.pkmn.raid.port.LevelView;
import com.raids.pkmn.raid.port.PokemonDirectory;
import com.raids.pkmn.raid.port.PokemonView;
import com.raids.pkmn.raid.repository.RaidConfirmationJpaRepository;
import com.raids.pkmn.raid.repository.RaidJpaRepository;
import com.raids.pkmn.raid.response.RaidPageResponse;
import com.raids.pkmn.raid.response.RaidResponse;
import com.raids.pkmn.raid.response.RaidSprites;

/**
 * Lógica de uso de las raids convocadas (change add-raid-persistence-and-realtime):
 * publicación validada, listado de activas, confirmación de asistencia por usuario,
 * borrado por el creador y limpieza de la retención de 24 horas.
 *
 * El ciclo de vida se gobierna contra el reloj del servidor: una raid está activa
 * hasta 20 minutos después de su hora establecida; la limpieza elimina las raids
 * cuya hora ocurrió hace más de 24 horas.
 */
@Service
public class RaidService {

    /** Una raid está activa hasta este margen después de su hora establecida. */
    public static final Duration ACTIVE_WINDOW = Duration.ofMinutes(20);
    /** Ventana máxima de publicación: hasta 3 horas por delante del reloj del servidor. */
    public static final Duration MAX_SCHEDULE_AHEAD = Duration.ofHours(3);
    /** Retención: las raids se eliminan 24 horas después de su hora establecida. */
    public static final Duration RETENTION = Duration.ofHours(24);
    /** Máximo de raids activas simultáneas por usuario (anti-spam, change unify-naming-and-harden-raids). */
    public static final int MAX_ACTIVE_RAIDS_PER_USER = 20;

    private final RaidJpaRepository raidRepository;
    private final RaidConfirmationJpaRepository confirmationRepository;
    private final GymDirectory gymDirectory;
    private final LevelDirectory levelDirectory;
    private final PokemonDirectory pokemonDirectory;
    private final ApplicationEventPublisher eventPublisher;

    public RaidService(RaidJpaRepository raidRepository,
                       RaidConfirmationJpaRepository confirmationRepository,
                       GymDirectory gymDirectory,
                       LevelDirectory levelDirectory,
                       PokemonDirectory pokemonDirectory,
                       ApplicationEventPublisher eventPublisher) {
        this.raidRepository = raidRepository;
        this.confirmationRepository = confirmationRepository;
        this.gymDirectory = gymDirectory;
        this.levelDirectory = levelDirectory;
        this.pokemonDirectory = pokemonDirectory;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Publica una raid validando la hora contra el reloj del servidor: debe ser
     * posterior o igual a {@code now} y no superar las 3 horas por delante.
     * Publica el evento {@code raid_created}; se difunde a los clientes conectados
     * tras el commit de esta transacción.
     */
    @Transactional
    public RaidResponse create(RaidCreateCommand command, String username) {
        OffsetDateTime now = OffsetDateTime.now();
        validateSchedule(command.raidTime(), now);
        if (!gymDirectory.exists(command.gymId())) {
            throw new UnknownGymException();
        }
        if (!levelDirectory.exists(command.levelId())) {
            throw new UnknownLevelException();
        }
        if (raidRepository.countByCreatedByAndRaidTimeAfter(
                username, now.minus(ACTIVE_WINDOW)) >= MAX_ACTIVE_RAIDS_PER_USER) {
            throw new RaidLimitExceededException(MAX_ACTIVE_RAIDS_PER_USER);
        }
        Raid raid = new Raid(
                UUID.randomUUID(),
                command.gymId(),
                username,
                command.bossId(),
                command.bossName(),
                String.join(",", command.bossTypes() == null ? List.of() : command.bossTypes()),
                command.bossShiny(),
                command.bossDark(),
                command.levelId(),
                command.gymColor(),
                command.weatherBoosted(),
                command.round(),
                command.initialConfirmed(),
                command.raidTime(),
                now);
        Raid saved = raidRepository.save(raid);
        RaidResponse response = toResponse(saved, username);
        eventPublisher.publishEvent(RaidEvent.created(response));
        return response;
    }

    /**
     * Raids activas (hora establecida + 20 minutos posterior a {@code now})
     * paginadas en servidor, con los datos de gimnasio, nivel y sprite del jefe
     * resueltos en lote solo sobre el contenido de la página y el conteo de
     * confirmados marcado para el usuario actual (change
     * unify-naming-and-harden-raids).
     */
    @Transactional(readOnly = true)
    public RaidPageResponse listActive(String username, int page, int size) {
        OffsetDateTime now = OffsetDateTime.now();
        Page<Raid> raids = raidRepository.findByRaidTimeAfter(
                now.minus(ACTIVE_WINDOW), PageRequest.of(page, size));
        if (raids.isEmpty()) {
            return RaidPageResponse.from(Page.empty(raids.getPageable()));
        }
        List<Raid> content = raids.getContent();
        List<UUID> raidIds = content.stream().map(Raid::getId).toList();
        Map<UUID, Long> confirmedCounts = confirmationRepository.findByRaidIdIn(raidIds).stream()
                .collect(Collectors.groupingBy(RaidConfirmation::getRaidId, Collectors.counting()));
        Set<UUID> confirmedByMe = confirmationRepository.findByRaidIdInAndUsername(raidIds, username).stream()
                .map(RaidConfirmation::getRaidId)
                .collect(Collectors.toSet());
        Map<UUID, GymView> gyms = gymDirectory.findAllByIds(
                raids.stream().map(Raid::getGymId).distinct().toList());
        Map<UUID, LevelView> levels = levelDirectory.findAllByIds(
                raids.stream().map(Raid::getLevelId).distinct().toList());
        Map<Integer, PokemonView> pokemons = pokemonCatalog(content);

        return RaidPageResponse.from(raids.map(raid -> {
            PokemonView pokemon = pokemons.get(raid.getBossId());
            int confirmedCount = (int) (raid.getInitialConfirmed()
                    + confirmedCounts.getOrDefault(raid.getId(), 0L));
            return toResponse(raid,
                    gymResponse(gyms.get(raid.getGymId())),
                    levelResponse(levels.get(raid.getLevelId())),
                    pokemonSprites(pokemon),
                    splitTypes(raid.getBossTypes()),
                    confirmedCount,
                    confirmedByMe.contains(raid.getId()), username);
        }));
    }

    /**
     * Confirma la asistencia del usuario a una raid activa. Idempotente: si ya
     * había confirmado, no duplica el conteo. La inserción es atómica
     * ({@code ON CONFLICT DO NOTHING} sobre la PK compuesta), de modo que dos
     * confirmaciones concurrentes del mismo usuario no violan la PK ni devuelven
     * 500 (hallazgo B4, change fix-confirm-race-condition). Si la raid se borrara
     * entre {@link #requireActiveRaid} y el insert, la violación de la FK se
     * traduce a {@link RaidNotFoundException} (404), coherente con el contrato
     * "404 si la raid no existe o ya no está activa". Publica
     * {@code raid_attendance_changed} solo cuando el conteo cambia; se difunde
     * tras el commit de esta transacción.
     */
    @Transactional
    public RaidResponse confirm(UUID raidId, String username) {
        Raid raid = requireActiveRaid(raidId);
        int inserted;
        try {
            inserted = confirmationRepository.insertIfAbsent(raidId, username, OffsetDateTime.now());
        } catch (DataIntegrityViolationException ex) {
            // La única violación de integridad posible en esta sentencia es la FK
            // de raid_id (la raid fue borrada a mitad de vuelo): el conflicto de PK
            // lo absorbe ON CONFLICT. Ver javadoc de insertIfAbsent.
            throw new RaidNotFoundException(raidId);
        }
        RaidResponse response = toResponse(raid, username);
        if (inserted > 0) {
            eventPublisher.publishEvent(RaidEvent.attendanceChanged(raidId, response.confirmedCount()));
        }
        return response;
    }

    /**
     * Quita la confirmación de asistencia del usuario. Idempotente: si no había
     * confirmado, no modifica el conteo ni difunde eventos.
     */
    @Transactional
    public RaidResponse unconfirm(UUID raidId, String username) {
        Raid raid = requireActiveRaid(raidId);
        long removed = confirmationRepository.deleteByRaidIdAndUsername(raidId, username);
        RaidResponse response = toResponse(raid, username);
        if (removed > 0) {
            eventPublisher.publishEvent(RaidEvent.attendanceChanged(raidId, response.confirmedCount()));
        }
        return response;
    }

    /**
     * Elimina una raid y sus confirmaciones. Solo el creador puede eliminarla;
     * los demás usuarios reciben {@link AccessDeniedException} (403). Publica
     * {@code raid_deleted}; se difunde tras el commit de esta transacción.
     */
    @Transactional
    public void delete(UUID raidId, String username) {
        Raid raid = raidRepository.findById(raidId)
                .orElseThrow(() -> new RaidNotFoundException(raidId));
        if (!raid.getCreatedBy().equals(username)) {
            throw new AccessDeniedException("Solo el creador de la raid puede eliminarla");
        }
        confirmationRepository.deleteByRaidId(raidId);
        raidRepository.delete(raid);
        eventPublisher.publishEvent(RaidEvent.deleted(raidId));
    }

    /**
     * Limpieza de retención: elimina las raids cuya hora establecida ocurrió
     * hace más de 24 horas, junto con sus confirmaciones. La invoca el job
     * programado ({@code RaidCleanupJob}).
     */
    @Transactional
    public int cleanupExpired() {
        OffsetDateTime cutoff = OffsetDateTime.now().minus(RETENTION);
        List<UUID> expiredIds = raidRepository.findByRaidTimeBefore(cutoff).stream()
                .map(Raid::getId)
                .toList();
        if (expiredIds.isEmpty()) {
            return 0;
        }
        confirmationRepository.deleteByRaidIdIn(expiredIds);
        raidRepository.deleteAllById(expiredIds);
        return expiredIds.size();
    }

    /** Una raid está activa si su hora establecida más la ventana de 20 minutos es posterior a {@code now}. */
    public boolean isActive(Raid raid, OffsetDateTime now) {
        return raid.getRaidTime().plus(ACTIVE_WINDOW).isAfter(now);
    }

    private void validateSchedule(OffsetDateTime raidTime, OffsetDateTime now) {
        if (raidTime == null) {
            throw new InvalidRaidScheduleException("La hora de la raid es obligatoria");
        }
        if (raidTime.isBefore(now)) {
            throw new InvalidRaidScheduleException(
                    "La hora de la raid no puede ser anterior a la hora actual del servidor");
        }
        if (raidTime.isAfter(now.plus(MAX_SCHEDULE_AHEAD))) {
            throw new InvalidRaidScheduleException(
                    "La hora de la raid no puede ser más de 3 horas posterior a la hora actual del servidor");
        }
    }

    private Raid requireActiveRaid(UUID raidId) {
        Raid raid = raidRepository.findById(raidId)
                .orElseThrow(() -> new RaidNotFoundException(raidId));
        if (!isActive(raid, OffsetDateTime.now())) {
            throw new RaidNotFoundException("La raid no está activa o no existe");
        }
        return raid;
    }

    /**
     * Respuesta de una sola raid con sus datos dependientes resueltos por
     * consulta individual (creación, confirmación y borrado).
     */
    private RaidResponse toResponse(Raid raid, String username) {
        GymView gym = gymDirectory.findById(raid.getGymId()).orElse(null);
        LevelView level = levelDirectory.findById(raid.getLevelId()).orElse(null);
        PokemonView pokemon = pokemonDirectory.findById(raid.getBossId()).orElse(null);
        int confirmedCount = (int) (raid.getInitialConfirmed() + confirmationRepository.countByRaidId(raid.getId()));
        boolean confirmedByMe = confirmationRepository.existsByRaidIdAndUsername(raid.getId(), username);
        return toResponse(raid,
                gymResponse(gym),
                levelResponse(level),
                pokemonSprites(pokemon),
                splitTypes(raid.getBossTypes()),
                confirmedCount,
                confirmedByMe, username);
    }

    private RaidResponse toResponse(Raid raid, GymResponse gym, LevelResponse level, RaidSprites sprites,
                                    List<String> bossTypes, int confirmedCount,
                                    boolean confirmedByMe, String username) {
        boolean canDelete = username != null && username.equals(raid.getCreatedBy());
        return RaidResponse.of(raid, gym, level, sprites, bossTypes, confirmedCount,
                confirmedByMe, canDelete);
    }

    /** Sprites del jefe desde el catálogo; null si el pokemon no existe o no trae sprites. */
    private static RaidSprites pokemonSprites(PokemonView pokemon) {
        if (pokemon == null || (pokemon.frontDefault() == null && pokemon.frontShiny() == null)) {
            return null;
        }
        return new RaidSprites(pokemon.frontDefault(), pokemon.frontShiny());
    }

    /**
     * Catálogo Pokémon de la página resuelto en una sola pasada (change
     * decouple-raid-service, hallazgo 9): antes se recorría {@code findById} por
     * cada {@code bossId} distinto sobre una lista en memoria O(n).
     */
    private Map<Integer, PokemonView> pokemonCatalog(List<Raid> raids) {
        return pokemonDirectory.findAllByIds(
                raids.stream().map(Raid::getBossId).distinct().toList());
    }

    private GymResponse gymResponse(GymView gym) {
        return gym == null ? null : new GymResponse(gym.id(), gym.name(), gym.address(), gym.city(),
                new GpsCoordinates(gym.latitude(), gym.longitude()));
    }

    private LevelResponse levelResponse(LevelView level) {
        return level == null ? null
                : new LevelResponse(level.id(), level.description(), level.icon(), level.status());
    }

    private List<String> splitTypes(String bossTypes) {
        if (bossTypes == null || bossTypes.isBlank()) {
            return List.of();
        }
        return Arrays.stream(bossTypes.split(","))
                .map(String::trim)
                .filter(type -> !type.isEmpty())
                .toList();
    }
}