package com.raids.pkmn.gym.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.raids.pkmn.gym.application.port.out.GymRepository;
import com.raids.pkmn.gym.domain.GpsCoordinates;
import com.raids.pkmn.gym.domain.Gym;
import com.raids.pkmn.gym.domain.GymStatus;
import com.raids.pkmn.gym.domain.exception.GymDailyLimitExceededException;
import com.raids.pkmn.gym.domain.exception.GymNotFoundException;

/**
 * Caso de uso de escritura de gimnasios: creación por usuarios (nace
 * {@code PENDIENTE}, con cuota diaria) y moderación por administradores
 * (cambio de estado y edición de campos). Depende solo del puerto de salida
 * y de tipos de dominio.
 */
@Service
public class GymWriteService {

    /** Máximo de gimnasios creados por usuario en el día calendario (anti-spam). */
    public static final int MAX_GYMS_PER_DAY = 20;

    private static final ZoneId QUOTA_ZONE = ZoneId.of("America/Bogota");

    private final GymRepository gymRepository;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public GymWriteService(GymRepository gymRepository) {
        this(gymRepository, Clock.systemUTC());
    }

    GymWriteService(GymRepository gymRepository, Clock clock) {
        this.gymRepository = gymRepository;
        this.clock = clock;
    }

    /**
     * Crea un gimnasio en estado {@code PENDIENTE}, registrando autor y fecha.
     *
     * @throws GymDailyLimitExceededException si el usuario ya creó 20 gimnasios hoy ({@code America/Bogota}).
     */
    @Transactional
    public GymView create(CreateGymCommand command, String username) {
        LocalDate today = LocalDate.now(clock.withZone(QUOTA_ZONE));
        OffsetDateTime from = today.atStartOfDay(QUOTA_ZONE).toOffsetDateTime();
        OffsetDateTime to = today.plusDays(1).atStartOfDay(QUOTA_ZONE).toOffsetDateTime();
        // Serializa por usuario el conteo y la inserción para que creaciones
        // concurrentes no superen el máximo (change harden-creation-limits-concurrency).
        gymRepository.lockCreationLimitForUser(username);
        if (gymRepository.countByCreatedByAndCreatedAtBetween(username, from, to) >= MAX_GYMS_PER_DAY) {
            throw new GymDailyLimitExceededException(MAX_GYMS_PER_DAY);
        }
        Gym saved = gymRepository.save(new Gym(UUID.randomUUID(), command.name(), command.address(),
                command.city(), command.latitude(), command.longitude(),
                GymStatus.PENDIENTE, username, OffsetDateTime.now(clock)));
        return toView(saved);
    }

    /** Edita los campos de un gimnasio existente; el estado se mantiene. */
    @Transactional
    public GymView update(UUID id, UpdateGymCommand command) {
        Gym gym = gymRepository.findByIdForAdmin(id).orElseThrow(() -> new GymNotFoundException(id));
        gym.updateDetails(command.name(), command.address(), command.city(),
                command.latitude(), command.longitude());
        return toView(gymRepository.save(gym));
    }

    /** Cambia el estado de un gimnasio existente. */
    @Transactional
    public GymView changeStatus(UUID id, ChangeGymStatusCommand command) {
        Gym gym = gymRepository.findByIdForAdmin(id).orElseThrow(() -> new GymNotFoundException(id));
        gym.changeStatus(command.status());
        return toView(gymRepository.save(gym));
    }

    private static GymView toView(Gym gym) {
        return new GymView(gym.getId(), gym.getName(), gym.getAddress(), gym.getCity(),
                new GpsCoordinates(gym.getLatitude(), gym.getLongitude()), null,
                gym.getStatus(), gym.getCreatedBy(), gym.getCreatedAt());
    }
}
