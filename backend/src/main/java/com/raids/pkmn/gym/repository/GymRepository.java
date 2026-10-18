package com.raids.pkmn.gym.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.raids.pkmn.gym.model.GymInfoRecord;

/**
 * Repositorio de gimnasios con soporte de paginación y filtrado por ciudad y nivel de raid.
 */
public interface GymRepository {

    Page<GymInfoRecord> findAll(Pageable pageable);

    Page<GymInfoRecord> findAllByCity(String city, Pageable pageable);

    Page<GymInfoRecord> findAllByRaidLevel(Integer raidLevel, Pageable pageable);

    Page<GymInfoRecord> findAllByCityAndLevel(String city, Integer raidLevel, Pageable pageable);

    Optional<GymInfoRecord> findById(Long id);
}
