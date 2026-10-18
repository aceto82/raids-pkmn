package com.raids.pkmn.gym.repository;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Component;

import com.raids.pkmn.gym.data.GymDataLoader;
import com.raids.pkmn.gym.model.GymInfoRecord;

/**
 * Implementación en memoria del repositorio de gimnasios.
 * Los datos se cargan una única vez desde {@link GymDataLoader} y se filtran con Java Streams.
 */
@Component
public class GymRepositoryImpl implements GymRepository {

    private final List<GymInfoRecord> gyms;

    @Autowired
    public GymRepositoryImpl(GymDataLoader dataLoader) {
        this.gyms = dataLoader.getGyms();
    }

    @Override
    public Page<GymInfoRecord> findAll(Pageable pageable) {
        return page(gyms, pageable);
    }

    @Override
    public Page<GymInfoRecord> findAllByCity(String city, Pageable pageable) {
        return page(filter(gym -> gym.city().equals(city)), pageable);
    }

    @Override
    public Page<GymInfoRecord> findAllByRaidLevel(Integer raidLevel, Pageable pageable) {
        return page(filter(gym -> gym.raidLevel().equals(raidLevel)), pageable);
    }

    @Override
    public Page<GymInfoRecord> findAllByCityAndLevel(String city, Integer raidLevel, Pageable pageable) {
        return page(filter(gym -> gym.city().equals(city) && gym.raidLevel().equals(raidLevel)), pageable);
    }

    @Override
    public Optional<GymInfoRecord> findById(Long id) {
        return gyms.stream().filter(gym -> gym.id().equals(id)).findFirst();
    }

    private List<GymInfoRecord> filter(Predicate<GymInfoRecord> predicate) {
        return gyms.stream().filter(predicate).toList();
    }

    private Page<GymInfoRecord> page(List<GymInfoRecord> content, Pageable pageable) {
        int start = (int) pageable.getOffset();
        if (start >= content.size()) {
            return PageableExecutionUtils.getPage(List.of(), pageable, content::size);
        }
        int end = Math.min(start + pageable.getPageSize(), content.size());
        return PageableExecutionUtils.getPage(content.subList(start, end), pageable, content::size);
    }
}
