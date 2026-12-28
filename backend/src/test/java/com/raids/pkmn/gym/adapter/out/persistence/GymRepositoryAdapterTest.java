package com.raids.pkmn.gym.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import com.raids.pkmn.gym.domain.Gym;
import com.raids.pkmn.gym.domain.GymStatus;
import com.raids.pkmn.shared.pagination.Page;


/**
 * Test unitario de {@link GymRepositoryAdapter}: dispatch de filtros al
 * repositorio JPA, traducción de paginación a {@link Page} y delegación de
 * consultas por id. La semántica de los predicados del {@link Specification}
 * queda cubierta por {@code GymControllerTest}.
 */
class GymRepositoryAdapterTest {

    private static final UUID GYM_ID = UUID.fromString("c6a9f5fa-86cd-56b4-948b-0daa8e106eee");

    private static final Gym GYM = new Gym(GYM_ID, "A M D I S", "Calle 54", "Barrancabermeja", 7.06, -73.83);

    private static final Pageable PAGE = PageRequest.of(0, 20);

    private GymJpaRepository gymJpaRepository;
    private GymRepositoryAdapter adapter;

    @BeforeEach
    void setUp() {
        gymJpaRepository = mock(GymJpaRepository.class);
        adapter = new GymRepositoryAdapter(gymJpaRepository, mock(org.springframework.jdbc.core.JdbcTemplate.class));
    }

    @Test
    void searchWithoutFiltersDelegatesToFindAllAndTranslatesPage() {
        org.springframework.data.domain.Page<Gym> expected = new PageImpl<Gym>(List.of(GYM), PAGE, 1L);
        when(gymJpaRepository.findByStatus(GymStatus.ACTIVO, PAGE)).thenReturn(expected);

        com.raids.pkmn.shared.pagination.Page<Gym> result = adapter.search(null, null, 0, 20);

        assertThat(result.content()).containsExactly(GYM);
        assertThat(result.page()).isEqualTo(0);
        assertThat(result.size()).isEqualTo(20);
        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.totalPages()).isEqualTo(1);
        verify(gymJpaRepository).findByStatus(GymStatus.ACTIVO, PAGE);
    }

    @Test
    void searchWithCityDelegatesToFindByCity() {
        when(gymJpaRepository.findByCityAndStatus("Barrancabermeja", GymStatus.ACTIVO, PAGE)).thenReturn(new PageImpl<>(List.of(GYM)));

        com.raids.pkmn.shared.pagination.Page<Gym> result = adapter.search("Barrancabermeja", null, 0, 20);

        assertThat(result.content()).containsExactly(GYM);
        verify(gymJpaRepository).findByCityAndStatus("Barrancabermeja", GymStatus.ACTIVO, PAGE);
    }

    @Test
    void searchWithSearchTermDelegatesToSpecification() {
        when(gymJpaRepository.findAll(any(Specification.class), eq(PAGE)))
                .thenReturn(new PageImpl<>(List.of(GYM)));

        adapter.search(null, "amd", 0, 20);

        verify(gymJpaRepository).findAll(any(Specification.class), eq(PAGE));
    }

    @Test
    void searchWithCityAndSearchCombinesBothFiltersInSpecification() {
        when(gymJpaRepository.findAll(any(Specification.class), eq(PAGE)))
                .thenReturn(new PageImpl<>(List.of(GYM)));

        adapter.search("Barrancabermeja", "calle", 0, 20);

        verify(gymJpaRepository).findAll(any(Specification.class), eq(PAGE));
    }

    @Test
    void searchWithBlankSearchTermAndCityFiltersOnlyByCity() {
        when(gymJpaRepository.findByCityAndStatus("Barrancabermeja", GymStatus.ACTIVO, PAGE)).thenReturn(new PageImpl<>(List.of(GYM)));

        adapter.search("Barrancabermeja", "   ", 0, 20);

        verify(gymJpaRepository).findByCityAndStatus("Barrancabermeja", GymStatus.ACTIVO, PAGE);
        verify(gymJpaRepository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void findByIdDelegatesToRepository() {
        when(gymJpaRepository.findByIdAndStatus(GYM_ID, GymStatus.ACTIVO)).thenReturn(Optional.of(GYM));

        assertThat(adapter.findById(GYM_ID)).contains(GYM);
    }

    @Test
    void findAllByIdsIndexesByIdAndSkipsMissingIds() {
        UUID second = UUID.randomUUID();
        Gym other = new Gym(second, "Gym B", "Calle 10", "Barrancabermeja", 7.06, -73.85);
        UUID missing = UUID.randomUUID();
        when(gymJpaRepository.findAllById(List.of(GYM_ID, second, missing)))
                .thenReturn(List.of(GYM, other));

        Map<UUID, Gym> result = adapter.findAllByIds(List.of(GYM_ID, second, missing));

        assertThat(result).containsOnlyKeys(GYM_ID, second);
        assertThat(result.get(GYM_ID)).isEqualTo(GYM);
    }

    @Test
    void findAllByIdsExcludesNonActiveGyms() {
        UUID pendingId = java.util.UUID.randomUUID();
        Gym pending = new Gym(pendingId, "Pendiente", "Calle 9", "Bucaramanga", 7.1, -73.1,
                com.raids.pkmn.gym.domain.GymStatus.PENDIENTE, "usuario1",
                java.time.OffsetDateTime.now());
        when(gymJpaRepository.findAllById(List.of(GYM_ID, pendingId))).thenReturn(List.of(GYM, pending));

        Map<UUID, Gym> result = adapter.findAllByIds(List.of(GYM_ID, pendingId));

        assertThat(result).containsOnlyKeys(GYM_ID);
    }

    @Test
    void existsDelegatesToExistsById() {
        when(gymJpaRepository.existsByIdAndStatus(GYM_ID, GymStatus.ACTIVO)).thenReturn(true);

        assertThat(adapter.exists(GYM_ID)).isTrue();
    }

    @Test
    void findCitiesDelegatesToRepository() {
        when(gymJpaRepository.findCities(GymStatus.ACTIVO)).thenReturn(List.of("Barrancabermeja", "Bucaramanga"));

        assertThat(adapter.findCities()).containsExactly("Barrancabermeja", "Bucaramanga");
        verify(gymJpaRepository).findCities(GymStatus.ACTIVO);
    }

    @Test
    void searchAdminCombinesOptionalFiltersInSpecificationAndOrdersByCreatedAt() {
        org.springframework.data.domain.Pageable expected = PageRequest.of(1, 8,
                org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt")
                        .and(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC, "id")));
        when(gymJpaRepository.findAll(any(Specification.class), eq(expected)))
                .thenReturn(new PageImpl<>(List.of(GYM), expected, 9L));

        com.raids.pkmn.shared.pagination.Page<Gym> result = adapter.searchAdmin(
                GymStatus.PENDIENTE, "Bucaramanga", "calle", 1, 8);

        assertThat(result.page()).isEqualTo(1);
        assertThat(result.totalElements()).isEqualTo(9);
        verify(gymJpaRepository).findAll(any(Specification.class), eq(expected));
    }

    @Test
    void searchAdminWithoutStatusIncludesEveryStatus() {
        when(gymJpaRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(GYM)));

        adapter.searchAdmin(null, null, null, 0, 8);

        verify(gymJpaRepository).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void findAllCitiesDelegatesToRepository() {
        when(gymJpaRepository.findAllCities()).thenReturn(List.of("Barrancabermeja", "Bucaramanga"));

        assertThat(adapter.findAllCities()).containsExactly("Barrancabermeja", "Bucaramanga");
        verify(gymJpaRepository).findAllCities();
    }

    @Test
    void findCitiesByCreatedByDelegatesToRepository() {
        when(gymJpaRepository.findCitiesByCreatedBy("usuario1"))
                .thenReturn(List.of("Bucaramanga", "Barrancabermeja"));

        assertThat(adapter.findCitiesByCreatedBy("usuario1"))
                .containsExactly("Bucaramanga", "Barrancabermeja");
        verify(gymJpaRepository).findCitiesByCreatedBy("usuario1");
    }

    @Test
    void searchMyGymsOrdersByCreatedAtDescAndIdAsc() {
        org.springframework.data.domain.Pageable expected = PageRequest.of(1, 8,
                org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt")
                        .and(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC, "id")));
        when(gymJpaRepository.findAll(any(Specification.class), eq(expected)))
                .thenReturn(new PageImpl<>(List.of(GYM), expected, 9L));

        com.raids.pkmn.shared.pagination.Page<Gym> result = adapter.searchMyGyms(
                "usuario1", "Bucaramanga", "calle", 1, 8);

        assertThat(result.page()).isEqualTo(1);
        assertThat(result.totalElements()).isEqualTo(9);
        verify(gymJpaRepository).findAll(any(Specification.class), eq(expected));
    }

    @Test
    void searchMyGymsWithoutFiltersStillQueriesByOwner() {
        when(gymJpaRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(GYM)));

        adapter.searchMyGyms("usuario1", null, null, 0, 8);

        verify(gymJpaRepository).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void findIdsByCityDelegatesToRepository() {
        when(gymJpaRepository.findIdsByCity("Barrancabermeja", GymStatus.ACTIVO)).thenReturn(List.of(GYM_ID));

        assertThat(adapter.findIdsByCity("Barrancabermeja")).containsExactly(GYM_ID);
        verify(gymJpaRepository).findIdsByCity("Barrancabermeja", GymStatus.ACTIVO);
    }

    @Test
    void searchNearbyWithoutSearchDelegatesToSearchNearbyWithPagedRequest() {
        org.springframework.data.domain.Page<Gym> expected = new PageImpl<Gym>(List.of(GYM), PAGE, 1L);
        when(gymJpaRepository.searchNearby(7.06, -73.85, 40, GymStatus.ACTIVO, PAGE)).thenReturn(expected);

        com.raids.pkmn.shared.pagination.Page<Gym> result = adapter.searchNearby(7.06, -73.85, 40, null, 0, 20);

        assertThat(result.content()).containsExactly(GYM);
        assertThat(result.totalElements()).isEqualTo(1);
        verify(gymJpaRepository).searchNearby(7.06, -73.85, 40, GymStatus.ACTIVO, PAGE);
    }

    @Test
    void searchNearbyWithSearchTermDelegatesToLowercasedPatternQuery() {
        org.springframework.data.domain.Page<Gym> expected = new PageImpl<Gym>(List.of(GYM), PAGE, 1L);
        when(gymJpaRepository.searchNearbyWithSearch(7.06, -73.85, 25, "%centro%", GymStatus.ACTIVO, PAGE))
                .thenReturn(expected);

        com.raids.pkmn.shared.pagination.Page<Gym> result = adapter.searchNearby(7.06, -73.85, 25, "Centro", 0, 20);

        assertThat(result.content()).containsExactly(GYM);
        verify(gymJpaRepository).searchNearbyWithSearch(7.06, -73.85, 25, "%centro%", GymStatus.ACTIVO, PAGE);
    }

    @Test
    void searchNearbyEscapesPercentAsLiteral() {
        org.springframework.data.domain.Page<Gym> expected = new PageImpl<Gym>(List.of(GYM), PAGE, 1L);
        when(gymJpaRepository.searchNearbyWithSearch(7.06, -73.85, 25, "%100\\%%",
                GymStatus.ACTIVO, PAGE)).thenReturn(expected);

        adapter.searchNearby(7.06, -73.85, 25, "100%", 0, 20);

        verify(gymJpaRepository).searchNearbyWithSearch(7.06, -73.85, 25, "%100\\%%",
                GymStatus.ACTIVO, PAGE);
    }

    @Test
    void searchNearbyEscapesUnderscoreAsLiteral() {
        org.springframework.data.domain.Page<Gym> expected = new PageImpl<Gym>(List.of(GYM), PAGE, 1L);
        when(gymJpaRepository.searchNearbyWithSearch(7.06, -73.85, 25, "%a\\_b%",
                GymStatus.ACTIVO, PAGE)).thenReturn(expected);

        adapter.searchNearby(7.06, -73.85, 25, "a_b", 0, 20);

        verify(gymJpaRepository).searchNearbyWithSearch(7.06, -73.85, 25, "%a\\_b%",
                GymStatus.ACTIVO, PAGE);
    }

    @Test
    void searchNearbyEscapesBackslashBeforeWildcards() {
        org.springframework.data.domain.Page<Gym> expected = new PageImpl<Gym>(List.of(GYM), PAGE, 1L);
        when(gymJpaRepository.searchNearbyWithSearch(7.06, -73.85, 25, "%a\\\\b%",
                GymStatus.ACTIVO, PAGE)).thenReturn(expected);

        adapter.searchNearby(7.06, -73.85, 25, "a\\b", 0, 20);

        verify(gymJpaRepository).searchNearbyWithSearch(7.06, -73.85, 25, "%a\\\\b%",
                GymStatus.ACTIVO, PAGE);
    }

    @Test
    void searchNearbyWithBlankSearchTermUsesPlainNearbyQuery() {
        org.springframework.data.domain.Page<Gym> expected = new PageImpl<Gym>(List.of(GYM), PAGE, 1L);
        when(gymJpaRepository.searchNearby(7.06, -73.85, 40, GymStatus.ACTIVO, PAGE)).thenReturn(expected);

        adapter.searchNearby(7.06, -73.85, 40, "   ", 0, 20);

        verify(gymJpaRepository).searchNearby(7.06, -73.85, 40, GymStatus.ACTIVO, PAGE);
        verify(gymJpaRepository, never()).searchNearbyWithSearch(anyDouble(), anyDouble(),
                org.mockito.ArgumentMatchers.anyInt(), any(), any(), any());
    }

    @Test
    void findIdsWithinRadiusDelegatesToRepository() {
        when(gymJpaRepository.findIdsWithinRadius(7.06, -73.85, 40, GymStatus.ACTIVO)).thenReturn(List.of(GYM_ID));

        assertThat(adapter.findIdsWithinRadius(7.06, -73.85, 40)).containsExactly(GYM_ID);
        verify(gymJpaRepository).findIdsWithinRadius(7.06, -73.85, 40, GymStatus.ACTIVO);
    }
}
