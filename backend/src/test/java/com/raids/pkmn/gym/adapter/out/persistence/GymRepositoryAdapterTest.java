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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import com.raids.pkmn.gym.application.GymPage;
import com.raids.pkmn.gym.domain.Gym;

/**
 * Test unitario de {@link GymRepositoryAdapter}: dispatch de filtros al
 * repositorio JPA, traducción {@code Page} → {@code GymPage} y delegación de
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
        adapter = new GymRepositoryAdapter(gymJpaRepository);
    }

    @Test
    void searchWithoutFiltersDelegatesToFindAllAndTranslatesPage() {
        Page<Gym> expected = new PageImpl<Gym>(List.of(GYM), PAGE, 1L);
        when(gymJpaRepository.findAll(PAGE)).thenReturn(expected);

        GymPage<Gym> result = adapter.search(null, null, 0, 20);

        assertThat(result.content()).containsExactly(GYM);
        assertThat(result.page()).isEqualTo(0);
        assertThat(result.size()).isEqualTo(20);
        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.totalPages()).isEqualTo(1);
        verify(gymJpaRepository).findAll(PAGE);
    }

    @Test
    void searchWithCityDelegatesToFindByCity() {
        when(gymJpaRepository.findByCity("Barrancabermeja", PAGE)).thenReturn(new PageImpl<>(List.of(GYM)));

        GymPage<Gym> result = adapter.search("Barrancabermeja", null, 0, 20);

        assertThat(result.content()).containsExactly(GYM);
        verify(gymJpaRepository).findByCity("Barrancabermeja", PAGE);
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
        when(gymJpaRepository.findByCity("Barrancabermeja", PAGE)).thenReturn(new PageImpl<>(List.of(GYM)));

        adapter.search("Barrancabermeja", "   ", 0, 20);

        verify(gymJpaRepository).findByCity("Barrancabermeja", PAGE);
        verify(gymJpaRepository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void findByIdDelegatesToRepository() {
        when(gymJpaRepository.findById(GYM_ID)).thenReturn(Optional.of(GYM));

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
    void existsDelegatesToExistsById() {
        when(gymJpaRepository.existsById(GYM_ID)).thenReturn(true);

        assertThat(adapter.exists(GYM_ID)).isTrue();
    }

    @Test
    void findCitiesDelegatesToRepository() {
        when(gymJpaRepository.findCities()).thenReturn(List.of("Barrancabermeja", "Bucaramanga"));

        assertThat(adapter.findCities()).containsExactly("Barrancabermeja", "Bucaramanga");
        verify(gymJpaRepository).findCities();
    }

    @Test
    void findIdsByCityDelegatesToRepository() {
        when(gymJpaRepository.findIdsByCity("Barrancabermeja")).thenReturn(List.of(GYM_ID));

        assertThat(adapter.findIdsByCity("Barrancabermeja")).containsExactly(GYM_ID);
        verify(gymJpaRepository).findIdsByCity("Barrancabermeja");
    }

    @Test
    void searchNearbyWithoutSearchDelegatesToSearchNearbyWithPagedRequest() {
        Page<Gym> expected = new PageImpl<Gym>(List.of(GYM), PAGE, 1L);
        when(gymJpaRepository.searchNearby(7.06, -73.85, 40, PAGE)).thenReturn(expected);

        GymPage<Gym> result = adapter.searchNearby(7.06, -73.85, 40, null, 0, 20);

        assertThat(result.content()).containsExactly(GYM);
        assertThat(result.totalElements()).isEqualTo(1);
        verify(gymJpaRepository).searchNearby(7.06, -73.85, 40, PAGE);
    }

    @Test
    void searchNearbyWithSearchTermDelegatesToLowercasedPatternQuery() {
        Page<Gym> expected = new PageImpl<Gym>(List.of(GYM), PAGE, 1L);
        when(gymJpaRepository.searchNearbyWithSearch(7.06, -73.85, 25, "%centro%", PAGE))
                .thenReturn(expected);

        GymPage<Gym> result = adapter.searchNearby(7.06, -73.85, 25, "Centro", 0, 20);

        assertThat(result.content()).containsExactly(GYM);
        verify(gymJpaRepository).searchNearbyWithSearch(7.06, -73.85, 25, "%centro%", PAGE);
    }

    @Test
    void searchNearbyWithBlankSearchTermUsesPlainNearbyQuery() {
        Page<Gym> expected = new PageImpl<Gym>(List.of(GYM), PAGE, 1L);
        when(gymJpaRepository.searchNearby(7.06, -73.85, 40, PAGE)).thenReturn(expected);

        adapter.searchNearby(7.06, -73.85, 40, "   ", 0, 20);

        verify(gymJpaRepository).searchNearby(7.06, -73.85, 40, PAGE);
        verify(gymJpaRepository, never()).searchNearbyWithSearch(anyDouble(), anyDouble(),
                org.mockito.ArgumentMatchers.anyInt(), any(), any());
    }

    @Test
    void findIdsWithinRadiusDelegatesToRepository() {
        when(gymJpaRepository.findIdsWithinRadius(7.06, -73.85, 40)).thenReturn(List.of(GYM_ID));

        assertThat(adapter.findIdsWithinRadius(7.06, -73.85, 40)).containsExactly(GYM_ID);
        verify(gymJpaRepository).findIdsWithinRadius(7.06, -73.85, 40);
    }
}
