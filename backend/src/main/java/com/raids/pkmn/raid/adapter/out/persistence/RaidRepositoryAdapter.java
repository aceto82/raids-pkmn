package com.raids.pkmn.raid.adapter.out.persistence;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.raids.pkmn.raid.application.port.out.RaidPage;
import com.raids.pkmn.raid.application.port.out.RaidRepository;
import com.raids.pkmn.raid.domain.Raid;

/**
 * Adapter de {@link RaidRepository} sobre el repositorio Spring Data
 * {@link RaidJpaRepository}: única clase de la aplicación de persistencia que
 * conoce Spring Data para raids y traduce su paginación a {@link RaidPage}.
 */
@Component
public class RaidRepositoryAdapter implements RaidRepository {

    private final RaidJpaRepository raidJpaRepository;
    private final JdbcTemplate jdbcTemplate;

    public RaidRepositoryAdapter(RaidJpaRepository raidJpaRepository, JdbcTemplate jdbcTemplate) {
        this.raidJpaRepository = raidJpaRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<Raid> findById(UUID id) {
        return raidJpaRepository.findById(id);
    }

    @Override
    public Raid save(Raid raid) {
        return raidJpaRepository.save(raid);
    }

    @Override
    public void delete(Raid raid) {
        raidJpaRepository.delete(raid);
    }

    @Override
    public void deleteAllById(Collection<UUID> ids) {
        raidJpaRepository.deleteAllById(ids);
    }

    @Override
    public RaidPage<Raid> findByRaidTimeAfter(OffsetDateTime cutoff, int page, int size) {
        Page<Raid> result = raidJpaRepository.findByRaidTimeAfter(cutoff, PageRequest.of(page, size));
        return new RaidPage<>(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Override
    public RaidPage<Raid> findByRaidTimeAfterAndGymIdIn(OffsetDateTime cutoff, Collection<UUID> gymIds,
                                                         int page, int size) {
        Page<Raid> result = raidJpaRepository.findByRaidTimeAfterAndGymIdIn(
                cutoff, gymIds, PageRequest.of(page, size));
        return new RaidPage<>(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Override
    public List<Raid> findAllByRaidTimeAfterAndGymIdIn(OffsetDateTime cutoff, Collection<UUID> gymIds) {
        return raidJpaRepository.findAllByRaidTimeAfterAndGymIdIn(cutoff, gymIds);
    }

    @Override
    public void lockCreationLimitForUser(String createdBy) {
        // Advisory lock transaccional de PostgreSQL (namespace 1 = raids): se
        // ejecuta con JdbcTemplate porque Hibernate rechaza un SELECT nativo
        // bajo @Modifying (design de harden-creation-limits-concurrency).
        // query() y no update(): pgjdbc rechaza executeUpdate() sobre SELECT.
        jdbcTemplate.query("SELECT pg_advisory_xact_lock(1, hashtext(?))",
                (org.springframework.jdbc.core.RowCallbackHandler) resultSet -> {
                }, createdBy);
    }

    @Override
    public long countByCreatedByAndRaidTimeAfter(String createdBy, OffsetDateTime cutoff) {
        return raidJpaRepository.countByCreatedByAndRaidTimeAfter(createdBy, cutoff);
    }

    @Override
    public List<Raid> findByRaidTimeBefore(OffsetDateTime cutoff) {
        return raidJpaRepository.findByRaidTimeBefore(cutoff);
    }
}
