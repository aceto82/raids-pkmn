package com.raids.pkmn.gym.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import com.raids.pkmn.gym.entity.Gym;
import com.raids.pkmn.gym.exception.GymNotFoundException;
import com.raids.pkmn.gym.repository.GymJpaRepository;

/**
 * Test unitario de {@link GymService}: dispatch de filtros al repositorio JPA y detalle por UUID.
 */
class GymServiceTest {

    private static final UUID GYM_ID = UUID.fromString("c6a9f5fa-86cd-56b4-948b-0daa8e106eee");

    private static final Gym GYM = new Gym(GYM_ID, "A M D I S", "Calle 54", "Barrancabermeja", 7.06, -73.83);

    private static final Pageable PAGE = PageRequest.of(0, 20);

    private GymJpaRepository gymRepository;
    private GymService gymService;

    @BeforeEach
    void setUp() {
        gymRepository = mock(GymJpaRepository.class);
        gymService = new GymService(gymRepository);
    }

    @Test
    void searchWithoutFiltersDelegatesToFindAll() {
        Page<Gym> expected = new PageImpl<>(List.of(GYM));
        when(gymRepository.findAll(PAGE)).thenReturn(expected);

        Page<Gym> result = gymService.search(null, null, 0, 20);

        assertThat(result).isSameAs(expected);
        verify(gymRepository).findAll(PAGE);
    }

    @Test
    void searchWithCityDelegatesToFindByCity() {
        Page<Gym> expected = new PageImpl<>(List.of(GYM));
        when(gymRepository.findByCity("Barrancabermeja", PAGE)).thenReturn(expected);

        Page<Gym> result = gymService.search("Barrancabermeja", null, 0, 20);

        assertThat(result).isSameAs(expected);
        verify(gymRepository).findByCity("Barrancabermeja", PAGE);
    }

    @Test
    void searchWithSearchTermDelegatesToSpecification() {
        Page<Gym> expected = new PageImpl<>(List.of(GYM));
        when(gymRepository.findAll(any(Specification.class), eq(PAGE))).thenReturn(expected);

        Page<Gym> result = gymService.search(null, "amd", 0, 20);

        assertThat(result).isSameAs(expected);
        verify(gymRepository).findAll(any(Specification.class), eq(PAGE));
    }

    @Test
    void searchWithCityAndSearchCombinesBothFiltersInSpecification() {
        Page<Gym> expected = new PageImpl<>(List.of(GYM));
        when(gymRepository.findAll(any(Specification.class), eq(PAGE))).thenReturn(expected);

        Page<Gym> result = gymService.search("Barrancabermeja", "calle", 0, 20);

        assertThat(result).isSameAs(expected);
        verify(gymRepository).findAll(any(Specification.class), eq(PAGE));
    }

    @Test
    void searchWithBlankSearchTermAndCityFiltersOnlyByCity() {
        Page<Gym> expected = new PageImpl<>(List.of(GYM));
        when(gymRepository.findByCity("Barrancabermeja", PAGE)).thenReturn(expected);

        Page<Gym> result = gymService.search("Barrancabermeja", "   ", 0, 20);

        assertThat(result).isSameAs(expected);
        verify(gymRepository).findByCity("Barrancabermeja", PAGE);
        verify(gymRepository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void getGymReturnsGymWhenItExists() {
        when(gymRepository.findById(GYM_ID)).thenReturn(Optional.of(GYM));

        assertThat(gymService.getGym(GYM_ID)).isEqualTo(GYM);
    }

    @Test
    void getGymThrowsWhenItDoesNotExist() {
        UUID missing = UUID.fromString("00000000-0000-0000-0000-000000000000");
        when(gymRepository.findById(missing)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> gymService.getGym(missing))
                .isInstanceOf(GymNotFoundException.class)
                .hasMessageContaining(missing.toString());
    }
}