package com.raids.pkmn.gym.repository;

import com.raids.pkmn.gym.model.GymInfoRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface GymRepository {

    Page<GymInfoRecord> findAll(Pageable pageable);

    Page<GymInfoRecord> findAllByCity(String city, Pageable pageable);

    Page<GymInfoRecord> findAllByRaidLevel(Integer level, Pageable pageable);

    Page<GymInfoRecord> findAllByCityAndLevel(String city, Integer level, Pageable pageable);

    Optional<GymInfoRecord> findById(Long id);
}
