package com.raids.pkmn.gym.service;

import com.raids.pkmn.gym.model.GymInfoRecord;
import com.raids.pkmn.gym.repository.GymRepository;
import com.raids.pkmn.gym.repository.GymRepositoryImpl;
import com.raids.pkmn.gym.response.GymPageResponse;
import com.raids.pkmn.gym.response.GymResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

import org.springframework.data.support.PageableExecutionUtils;

@Service
public class GymService {

    private final GymRepository repository;

    public GymService(GymDataLoader dataLoader) {
        this.repository = new GymRepositoryImpl(dataLoader.getAllGyms());
    }

    public Page<GymResponse> findAll(Pageable pageable, String city, Integer level) {
        Page<GymInfoRecord> result;
        if (city != null && level != null) {
            result = repository.findAllByCityAndLevel(city, level, pageable);
        } else if (city != null) {
            result = repository.findAllByCity(city, pageable);
        } else if (level != null) {
            result = repository.findAllByRaidLevel(level, pageable);
        } else {
            result = repository.findAll(pageable);
        }

        List<GymResponse> mapped = result.getContent().stream()
                .map(GymResponse::from)
                .toList();

        return PageableExecutionUtils.getPage(mapped, result.getPageable(), result::getTotalElements);
    }

    public Optional<GymInfoRecord> findById(Long id) {
        return repository.findById(id);
    }
}
