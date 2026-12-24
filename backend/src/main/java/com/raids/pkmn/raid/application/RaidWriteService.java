package com.raids.pkmn.raid.application;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.raids.pkmn.raid.application.port.out.GymDirectory;
import com.raids.pkmn.raid.application.port.out.GymView;
import com.raids.pkmn.raid.application.port.out.LevelDirectory;
import com.raids.pkmn.raid.application.port.out.LevelView;
import com.raids.pkmn.raid.application.port.out.PokemonDirectory;
import com.raids.pkmn.raid.application.port.out.PokemonView;
import com.raids.pkmn.raid.application.port.out.RaidConfirmationRepository;
import com.raids.pkmn.raid.application.port.out.RaidEventPublisher;
import com.raids.pkmn.raid.application.port.out.RaidRepository;
import com.raids.pkmn.raid.domain.Raid;
import com.raids.pkmn.raid.domain.RaidSchedule;
import com.raids.pkmn.raid.domain.exception.RaidLimitExceededException;
import com.raids.pkmn.raid.domain.exception.RaidNotFoundException;
import com.raids.pkmn.raid.domain.exception.UnknownGymException;
import com.raids.pkmn.raid.domain.exception.UnknownLevelException;

/**
 * Servicio de aplicación de escritura de raids: publicación, confirmaciones
 * de asistencia, borrado por el creador y limpieza de retención. Depende solo
 * de puertos de salida ({@code application.port.out}) y de tipos de dominio.
 */
@Service
public class RaidWriteService {

    /** Máximo de raids activas simultáneas por usuario (anti-spam, change unify-naming-and-harden-raids). */
    public static final int MAX_ACTIVE_RAIDS_PER_USER = 20;

    private final RaidRepository raidRepository;
    private final RaidConfirmationRepository confirmationRepository;
    private final GymDirectory gymDirectory;
    private final LevelDirectory levelDirectory;
    private final PokemonDirectory pokemonDirectory;
    private final RaidEventPublisher eventPublisher;
    private final Clock clock;

    public RaidWriteService(RaidRepository raidRepository,
                            RaidConfirmationRepository confirmationRepository,
                            GymDirectory gymDirectory,
                            LevelDirectory levelDirectory,
                            PokemonDirectory pokemonDirectory,
                            RaidEventPublisher eventPublisher,
                            Clock clock) {
        this.raidRepository = raidRepository;
        this.confirmationRepository = confirmationRepository;
        this.gymDirectory = gymDirectory;
        this.levelDirectory = levelDirectory;
        this.pokemonDirectory = pokemonDirectory;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    /**
     * Publica una raid validando la hora contra el reloj del servidor: debe ser
     * posterior o igual a {@code now} y no superar las 3 horas por delante.
     * Publica el evento {@code raid_created}; se difunde a los clientes conectados
     * tras el commit de esta transacción.
     */
    @Transactional
    public RaidDetailView create(RaidCreateCommand command, String username) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        RaidSchedule.validatePublication(command.raidTime(), now);
        if (!gymDirectory.exists(command.gymId())) {
            throw new UnknownGymException();
        }
        if (!levelDirectory.exists(command.levelId())) {
            throw new UnknownLevelException();
        }
        // Serializa por usuario el conteo y la inserción para que creaciones
        // concurrentes no superen el máximo (change harden-creation-limits-concurrency).
        raidRepository.lockCreationLimitForUser(username);
        if (raidRepository.countByCreatedByAndRaidTimeAfter(
                username, now.minus(RaidSchedule.ACTIVE_WINDOW)) >= MAX_ACTIVE_RAIDS_PER_USER) {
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
        RaidDetailView response = toResponse(saved, username);
        eventPublisher.publishCreated(response);
        return response;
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
    public RaidDetailView confirm(UUID raidId, String username) {
        Raid raid = requireActiveRaid(raidId);
        int inserted;
        try {
            inserted = confirmationRepository.insertIfAbsent(raidId, username, OffsetDateTime.now(clock));
        } catch (DataIntegrityViolationException ex) {
            // La única violación de integridad posible en esta sentencia es la FK
            // de raid_id (la raid fue borrada a mitad de vuelo): el conflicto de PK
            // lo absorbe ON CONFLICT. Ver javadoc de insertIfAbsent.
            throw new RaidNotFoundException(raidId);
        }
        RaidDetailView response = toResponse(raid, username);
        if (inserted > 0) {
            eventPublisher.publishAttendanceChanged(raidId, response.confirmedCount());
        }
        return response;
    }

    /**
     * Quita la confirmación de asistencia del usuario (idempotente). 404 si la
     * raid no existe o ya no está activa.
     */
    @Transactional
    public RaidDetailView unconfirm(UUID raidId, String username) {
        Raid raid = requireActiveRaid(raidId);
        long removed = confirmationRepository.deleteByRaidIdAndUsername(raidId, username);
        RaidDetailView response = toResponse(raid, username);
        if (removed > 0) {
            eventPublisher.publishAttendanceChanged(raidId, response.confirmedCount());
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
        if (!raid.canBeDeletedBy(username)) {
            throw new AccessDeniedException("Solo el creador de la raid puede eliminarla");
        }
        confirmationRepository.deleteByRaidId(raidId);
        raidRepository.delete(raid);
        eventPublisher.publishDeleted(raidId);
    }

    /**
     * Limpieza de retención: elimina las raids cuya hora establecida ocurrió
     * hace más de 24 horas, junto con sus confirmaciones. La invoca el job
     * programado ({@code RaidCleanupJob}).
     */
    @Transactional
    public int cleanupExpired() {
        OffsetDateTime cutoff = OffsetDateTime.now(clock).minus(RaidSchedule.RETENTION);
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

    private Raid requireActiveRaid(UUID raidId) {
        Raid raid = raidRepository.findById(raidId)
                .orElseThrow(() -> new RaidNotFoundException(raidId));
        if (!raid.isActive(OffsetDateTime.now(clock))) {
            throw new RaidNotFoundException("La raid no está activa o no existe");
        }
        return raid;
    }

    /**
     * Respuesta de una sola raid con sus datos dependientes resueltos por
     * consulta individual (creación, confirmación y borrado).
     */
    private RaidDetailView toResponse(Raid raid, String username) {
        GymView gym = gymDirectory.findById(raid.getGymId()).orElse(null);
        LevelView level = levelDirectory.findById(raid.getLevelId()).orElse(null);
        PokemonView pokemon = pokemonDirectory.findById(raid.getBossId()).orElse(null);
        int confirmedCount = (int) (raid.getInitialConfirmed() + confirmationRepository.countByRaidId(raid.getId()));
        boolean confirmedByMe = confirmationRepository.existsByRaidIdAndUsername(raid.getId(), username);
        return new RaidDetailView(raid, gym, level, pokemon, splitTypes(raid.getBossTypes()),
                confirmedCount, confirmedByMe, raid.canBeDeletedBy(username), null);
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
