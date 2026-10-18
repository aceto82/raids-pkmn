package com.raids.pkmn.gym.repository;

import com.raids.pkmn.gym.model.GymInfoRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class GymRepositoryImpl implements GymRepository {

    private final List<GymInfoRecord> gyms;

    public GymRepositoryImpl(List<GymInfoRecord> gyms) {
        this.gyms = gyms;
    }

    @Override
    public Page<GymInfoRecord> findAll(Pageable pageable) {
        return applyPage(gyms, pageable);
    }

    @Override
    public Page<GymInfoRecord> findAllByCity(String city, Pageable pageable) {
        List<GymInfoRecord> filtered = gyms.stream()
                .filter(gym -> gym.city() != null && gym.city().equalsIgnoreCase(city))
                .collect(Collectors.toList());
        return applyPage(filtered, pageable);
    }

    @Override
    public Page<GymInfoRecord> findAllByRaidLevel(Integer level, Pageable pageable) {
        List<GymInfoRecord> filtered = gyms.stream()
                .filter(gym -> gym.raidLevel() != null && gym.raidLevel().equals(level))
                .collect(Collectors.toList());
        return applyPage(filtered, pageable);
    }

    @Override
    public Page<GymInfoRecord> findAllByCityAndLevel(String city, Integer level, Pageable pageable) {
        List<GymInfoRecord> filtered = gyms.stream()
                .filter(gym -> gym.city() != null && gym.city().equalsIgnoreCase(city))
                .filter(gym -> gym.raidLevel() != null && gym.raidLevel().equals(level))
                .collect(Collectors.toList());
        return applyPage(filtered, pageable);
    }

    @Override
    public Optional<GymInfoRecord> findById(Long id) {
        return gyms.stream()
                .filter(gym -> gym.id() != null && gym.id().equals(id))
                .findFirst();
    }

    private Page<GymInfoRecord> applyPage(List<GymInfoRecord> list, Pageable pageable) {
        int start = Math.min((int) pageable.getOffset(), list.size());
        int end = Math.min(start + pageable.getPageSize(), list.size());
        List<GymInfoRecord> page = list.subList(start, end);
        return new PageImpl<>(page, pageable, list.size());
    }
}
