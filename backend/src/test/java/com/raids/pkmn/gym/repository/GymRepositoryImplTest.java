package com.raids.pkmn.gym.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.raids.pkmn.gym.data.GymDataLoader;
import com.raids.pkmn.gym.model.GpsCoordinates;
import com.raids.pkmn.gym.model.GymInfoRecord;

/**
 * Test unitario de {@link GymRepositoryImpl} sobre datos en memoria.
 */
class GymRepositoryImplTest {

    private static final List<GymInfoRecord> FIXTURE = List.of(
            new GymInfoRecord(1L, "Retiro", "Calle A", "Madrid", 5, new GpsCoordinates(40.4, -3.6)),
            new GymInfoRecord(2L, "Cibeles", "Calle B", "Madrid", 3, new GpsCoordinates(40.4, -3.7)),
            new GymInfoRecord(3L, "Senso-ji", "Calle C", "Tokyo", 3, new GpsCoordinates(35.7, 139.7)),
            new GymInfoRecord(4L, "Shibuya", "Calle D", "Tokyo", 5, new GpsCoordinates(35.6, 139.7)));

    private static final Pageable PAGE = PageRequest.of(0, 10);

    private GymRepositoryImpl repository;

    @BeforeEach
    void setUp() {
        GymDataLoader dataLoader = mock(GymDataLoader.class);
        when(dataLoader.getGyms()).thenReturn(FIXTURE);
        repository = new GymRepositoryImpl(dataLoader);
    }

    @Test
    void findAllReturnsAllItems() {
        Page<GymInfoRecord> result = repository.findAll(PAGE);

        assertThat(result.getContent()).hasSize(4);
        assertThat(result.getTotalElements()).isEqualTo(4);
        assertThat(result.getTotalPages()).isEqualTo(1);
    }

    @Test
    void findAllByCityReturnsOnlyMatchingCity() {
        Page<GymInfoRecord> result = repository.findAllByCity("Tokyo", PAGE);

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent()).allSatisfy(gym -> assertThat(gym.city()).isEqualTo("Tokyo"));
    }

    @Test
    void findAllByRaidLevelReturnsOnlyMatchingLevel() {
        Page<GymInfoRecord> result = repository.findAllByRaidLevel(5, PAGE);

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent()).allSatisfy(gym -> assertThat(gym.raidLevel()).isEqualTo(5));
    }

    @Test
    void findAllByCityAndLevelAppliesBothFilters() {
        Page<GymInfoRecord> result = repository.findAllByCityAndLevel("Tokyo", 3, PAGE);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).name()).isEqualTo("Senso-ji");
    }

    @Test
    void findByIdReturnsGymWhenItExists() {
        Optional<GymInfoRecord> result = repository.findById(4L);

        assertThat(result).isPresent();
        assertThat(result.get().name()).isEqualTo("Shibuya");
    }

    @Test
    void findByIdReturnsEmptyWhenItDoesNotExist() {
        Optional<GymInfoRecord> result = repository.findById(99L);

        assertThat(result).isEmpty();
    }

    @Test
    void findAllPaginatesResults() {
        Page<GymInfoRecord> result = repository.findAll(PageRequest.of(1, 2));

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(4);
        assertThat(result.getTotalPages()).isEqualTo(2);
        assertThat(result.getContent().get(0).id()).isEqualTo(3L);
    }
}
