package com.raids.pkmn.raid.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;

import com.raids.pkmn.raid.domain.Raid;
import com.raids.pkmn.shared.pagination.Page;

/**
 * Test unitario del adapter de persistencia de raids (change
 * add-backend-coverage-gate, hallazgo #13 del informe de revisión backend de
 * 2026-12-23): verifica la traducción de la paginación de Spring Data al tipo
 * propio de la aplicación y la emisión del advisory lock transaccional de
 * PostgreSQL. El repositorio JPA crudo ya se prueba sobre H2 en
 * {@link RaidRepositoryTest}; aquí el repositorio se mockea (patrón de
 * {@code GymRepositoryAdapterTest}).
 *
 * El advisory lock se verifica como emisión de la query nativa contra la base
 * de datos; su comportamiento real lo cubren los tests de integración del
 * servicio sobre PostgreSQL (H2 no soporta {@code pg_advisory_xact_lock}).
 */
class RaidRepositoryAdapterTest {

    private static final String ADVISORY_LOCK_SQL =
            "SELECT pg_advisory_xact_lock(1, hashtext(?))";
    private static final String USER = "ana";

    private RaidJpaRepository raidJpaRepository;
    private JdbcTemplate jdbcTemplate;
    private RaidRepositoryAdapter adapter;

    @BeforeEach
    void setUp() {
        raidJpaRepository = mock(RaidJpaRepository.class);
        jdbcTemplate = mock(JdbcTemplate.class);
        adapter = new RaidRepositoryAdapter(raidJpaRepository, jdbcTemplate);
    }

    private static Raid raid() {
        return new Raid(UUID.randomUUID(), UUID.randomUUID(), USER, 150, "Mewtwo",
                List.of("psychic"), false, false, UUID.randomUUID(), "yellow", false, 1, 1,
                OffsetDateTime.parse("2026-12-24T12:00:00Z"), OffsetDateTime.parse("2026-12-24T10:00:00Z"));
    }

    @Test
    void findByIdDelegatesToRepository() {
        Raid raid = raid();
        when(raidJpaRepository.findById(raid.getId())).thenReturn(Optional.of(raid));

        assertThat(adapter.findById(raid.getId())).contains(raid);

        verify(raidJpaRepository).findById(raid.getId());
        verifyNoMoreInteractions(raidJpaRepository);
    }

    @Test
    void saveAndDeleteDelegateToRepository() {
        Raid raid = raid();
        when(raidJpaRepository.save(raid)).thenReturn(raid);

        assertThat(adapter.save(raid)).isEqualTo(raid);

        adapter.delete(raid);

        verify(raidJpaRepository).save(raid);
        verify(raidJpaRepository).delete(raid);
        verifyNoMoreInteractions(raidJpaRepository);
    }

    @Test
    void findByRaidTimeAfterTranslatesSpringPageToApplicationPage() {
        OffsetDateTime cutoff = OffsetDateTime.parse("2026-12-24T11:40:00Z");
        List<Raid> content = List.of(raid(), raid());
        Pageable pageable = PageRequest.of(0, 20);
        org.springframework.data.domain.Page<Raid> springPage = new PageImpl<>(content, pageable, 42L);
        when(raidJpaRepository.findByRaidTimeAfter(cutoff, pageable)).thenReturn(springPage);

        Page<Raid> page = adapter.findByRaidTimeAfter(cutoff, 0, 20);

        assertThat(page.content()).containsExactlyElementsOf(content);
        assertThat(page.page()).isEqualTo(0);
        assertThat(page.size()).isEqualTo(20);
        assertThat(page.totalElements()).isEqualTo(42L);
        assertThat(page.totalPages()).isEqualTo(3);
        verify(raidJpaRepository).findByRaidTimeAfter(eq(cutoff), eq(pageable));
    }

    @Test
    void findByRaidTimeAfterAndGymIdInTranslatesSpringPageToApplicationPage() {
        OffsetDateTime cutoff = OffsetDateTime.parse("2026-12-24T11:40:00Z");
        Collection<UUID> gymIds = List.of(UUID.randomUUID(), UUID.randomUUID());
        List<Raid> content = List.of(raid());
        Pageable pageable = PageRequest.of(1, 10);
        org.springframework.data.domain.Page<Raid> springPage = new PageImpl<>(content, pageable, 11L);
        when(raidJpaRepository.findByRaidTimeAfterAndGymIdIn(cutoff, gymIds, pageable)).thenReturn(springPage);

        Page<Raid> page = adapter.findByRaidTimeAfterAndGymIdIn(cutoff, gymIds, 1, 10);

        assertThat(page.content()).containsExactlyElementsOf(content);
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(10);
        assertThat(page.totalElements()).isEqualTo(11L);
        assertThat(page.totalPages()).isEqualTo(2);
        verify(raidJpaRepository).findByRaidTimeAfterAndGymIdIn(eq(cutoff), eq(gymIds), eq(pageable));
    }

    @Test
    void findAllByRaidTimeAfterAndGymIdInDelegatesToRepository() {
        OffsetDateTime cutoff = OffsetDateTime.parse("2026-12-24T11:40:00Z");
        Collection<UUID> gymIds = List.of(UUID.randomUUID());
        List<Raid> raids = List.of(raid());
        when(raidJpaRepository.findAllByRaidTimeAfterAndGymIdIn(cutoff, gymIds)).thenReturn(raids);

        assertThat(adapter.findAllByRaidTimeAfterAndGymIdIn(cutoff, gymIds)).isEqualTo(raids);

        verify(raidJpaRepository).findAllByRaidTimeAfterAndGymIdIn(cutoff, gymIds);
        verifyNoMoreInteractions(raidJpaRepository);
    }

    @Test
    void lockCreationLimitForUserEmitsAdvisoryLockQuery() {
        adapter.lockCreationLimitForUser(USER);

        verify(jdbcTemplate).query(eq(ADVISORY_LOCK_SQL), any(RowCallbackHandler.class), eq(USER));
        verifyNoMoreInteractions(jdbcTemplate);
    }

    @Test
    void countByCreatedByAndRaidTimeAfterDelegatesToRepository() {
        OffsetDateTime cutoff = OffsetDateTime.parse("2026-12-24T11:40:00Z");
        when(raidJpaRepository.countByCreatedByAndRaidTimeAfter(USER, cutoff)).thenReturn(7L);

        assertThat(adapter.countByCreatedByAndRaidTimeAfter(USER, cutoff)).isEqualTo(7L);

        verify(raidJpaRepository).countByCreatedByAndRaidTimeAfter(USER, cutoff);
        verifyNoMoreInteractions(raidJpaRepository);
    }

    @Test
    void deleteByRaidTimeBeforeDelegatesToRepository() {
        OffsetDateTime cutoff = OffsetDateTime.parse("2026-12-23T11:40:00Z");
        when(raidJpaRepository.deleteByRaidTimeBefore(cutoff)).thenReturn(5L);

        assertThat(adapter.deleteByRaidTimeBefore(cutoff)).isEqualTo(5L);

        verify(raidJpaRepository).deleteByRaidTimeBefore(cutoff);
        verifyNoMoreInteractions(raidJpaRepository);
    }
}
