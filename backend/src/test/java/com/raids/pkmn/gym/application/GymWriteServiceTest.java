package com.raids.pkmn.gym.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.raids.pkmn.gym.application.port.out.GymRepository;
import com.raids.pkmn.gym.domain.Gym;
import com.raids.pkmn.gym.domain.GymStatus;
import com.raids.pkmn.gym.domain.exception.GymDailyLimitExceededException;
import com.raids.pkmn.gym.domain.exception.GymNotFoundException;

class GymWriteServiceTest {

    private static final CreateGymCommand COMMAND =
            new CreateGymCommand("Nuevo Gym", "Calle 1", "Bucaramanga", 7.1, -73.1);

    private GymRepository gymRepository;
    private GymWriteService writeService;

    @BeforeEach
    void setUp() {
        gymRepository = mock(GymRepository.class);
        // 22-dic-2026 15:00 UTC = 10:00 en America/Bogota.
        Clock clock = Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"), ZoneId.of("UTC"));
        writeService = new GymWriteService(gymRepository, clock);
    }

    @Test
    void createSavesPendingGymWithAuthorAndDate() {
        when(gymRepository.countByCreatedByAndCreatedAtBetween(any(), any(), any())).thenReturn(0L);
        when(gymRepository.save(any(Gym.class))).thenAnswer(invocation -> invocation.getArgument(0));

        GymView result = writeService.create(COMMAND, "usuario1");

        assertThat(result.status()).isEqualTo(GymStatus.PENDIENTE);
        assertThat(result.createdBy()).isEqualTo("usuario1");
        assertThat(result.createdAt()).isEqualTo(OffsetDateTime.parse("2026-12-22T15:00:00Z"));
        verify(gymRepository).save(any(Gym.class));
    }

    @Test
    void createRejectsWhenDailyLimitReached() {
        when(gymRepository.countByCreatedByAndCreatedAtBetween(any(), any(), any()))
                .thenReturn((long) GymWriteService.MAX_GYMS_PER_DAY);

        assertThatThrownBy(() -> writeService.create(COMMAND, "usuario1"))
                .isInstanceOf(GymDailyLimitExceededException.class);
    }

    @Test
    void createAllowsWhenBelowDailyLimit() {
        when(gymRepository.countByCreatedByAndCreatedAtBetween(any(), any(), any()))
                .thenReturn((long) GymWriteService.MAX_GYMS_PER_DAY - 1);
        when(gymRepository.save(any(Gym.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(writeService.create(COMMAND, "usuario1").status()).isEqualTo(GymStatus.PENDIENTE);
    }

    @Test
    void changeStatusUpdatesAndSaves() {
        UUID id = UUID.randomUUID();
        Gym gym = new Gym(id, "Nuevo", "Calle 1", "Bucaramanga", 7.1, -73.1,
                GymStatus.PENDIENTE, "usuario1", OffsetDateTime.now());
        when(gymRepository.findByIdForAdmin(id)).thenReturn(Optional.of(gym));
        when(gymRepository.save(any(Gym.class))).thenAnswer(invocation -> invocation.getArgument(0));

        GymView result = writeService.changeStatus(id, new ChangeGymStatusCommand(GymStatus.ACTIVO));

        assertThat(result.status()).isEqualTo(GymStatus.ACTIVO);
    }

    @Test
    void updateEditsFieldsKeepingStatus() {
        UUID id = UUID.randomUUID();
        Gym gym = new Gym(id, "Nuevo", "Calle 1", "Bucaramanga", 7.1, -73.1,
                GymStatus.ACTIVO, null, OffsetDateTime.now());
        when(gymRepository.findByIdForAdmin(id)).thenReturn(Optional.of(gym));
        when(gymRepository.save(any(Gym.class))).thenAnswer(invocation -> invocation.getArgument(0));

        GymView result = writeService.update(id,
                new UpdateGymCommand("Corregido", "Calle 2", "Bucaramanga", 7.2, -73.2));

        assertThat(result.name()).isEqualTo("Corregido");
        assertThat(result.status()).isEqualTo(GymStatus.ACTIVO);
    }

    @Test
    void updateThrowsWhenGymDoesNotExist() {
        UUID missing = UUID.randomUUID();
        when(gymRepository.findByIdForAdmin(missing)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> writeService.update(missing,
                new UpdateGymCommand("X", "Y", "Z", 7.1, -73.1)))
                .isInstanceOf(GymNotFoundException.class);
    }
}
