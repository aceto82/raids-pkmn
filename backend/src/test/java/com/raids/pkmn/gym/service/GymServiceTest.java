package com.raids.pkmn.gym.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.raids.pkmn.gym.exception.GymNotFoundException;
import com.raids.pkmn.gym.model.GpsCoordinates;
import com.raids.pkmn.gym.model.GymInfoRecord;
import com.raids.pkmn.gym.repository.GymRepository;

/**
 * Test unitario de {@link GymService}: dispatch de filtros al repositorio y detalle por ID.
 */
class GymServiceTest {

    private static final GymInfoRecord GYM =
            new GymInfoRecord(1L, "Retiro", "Calle A", "Madrid", 5, new GpsCoordinates(40.4, -3.6));

    private static final Pageable PAGE = PageRequest.of(0, 20);

    private GymRepository gymRepository;
    private GymService gymService;

    @BeforeEach
    void setUp() {
        gymRepository = mock(GymRepository.class);
        gymService = new GymService(gymRepository);
    }

    @Test
    void searchWithoutFiltersDelegatesToFindAll() {
        Page<GymInfoRecord> expected = new PageImpl<>(List.of(GYM));
        when(gymRepository.findAll(PAGE)).thenReturn(expected);

        Page<GymInfoRecord> result = gymService.search(null, null, 0, 20);

        assertThat(result).isSameAs(expected);
        verify(gymRepository).findAll(PAGE);
    }

    @Test
    void searchWithCityOnlyDelegatesToFindAllByCity() {
        Page<GymInfoRecord> expected = new PageImpl<>(List.of(GYM));
        when(gymRepository.findAllByCity("Madrid", PAGE)).thenReturn(expected);

        Page<GymInfoRecord> result = gymService.search("Madrid", null, 0, 20);

        assertThat(result).isSameAs(expected);
        verify(gymRepository).findAllByCity("Madrid", PAGE);
    }

    @Test
    void searchWithLevelOnlyDelegatesToFindAllByRaidLevel() {
        Page<GymInfoRecord> expected = new PageImpl<>(List.of(GYM));
        when(gymRepository.findAllByRaidLevel(5, PAGE)).thenReturn(expected);

        Page<GymInfoRecord> result = gymService.search(null, 5, 0, 20);

        assertThat(result).isSameAs(expected);
        verify(gymRepository).findAllByRaidLevel(5, PAGE);
    }

    @Test
    void searchWithCityAndLevelDelegatesToFindAllByCityAndLevel() {
        Page<GymInfoRecord> expected = new PageImpl<>(List.of(GYM));
        when(gymRepository.findAllByCityAndLevel("Madrid", 5, PAGE)).thenReturn(expected);

        Page<GymInfoRecord> result = gymService.search("Madrid", 5, 0, 20);

        assertThat(result).isSameAs(expected);
        verify(gymRepository).findAllByCityAndLevel("Madrid", 5, PAGE);
    }

    @Test
    void getGymReturnsGymWhenItExists() {
        when(gymRepository.findById(1L)).thenReturn(Optional.of(GYM));

        assertThat(gymService.getGym(1L)).isEqualTo(GYM);
    }

    @Test
    void getGymThrowsWhenItDoesNotExist() {
        when(gymRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> gymService.getGym(99L))
                .isInstanceOf(GymNotFoundException.class)
                .hasMessageContaining("99");
    }
}
