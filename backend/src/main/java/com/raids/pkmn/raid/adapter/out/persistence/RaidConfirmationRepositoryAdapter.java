package com.raids.pkmn.raid.adapter.out.persistence;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.raids.pkmn.raid.application.port.out.RaidConfirmationRepository;
import com.raids.pkmn.raid.domain.RaidConfirmation;

/**
 * Adapter de {@link RaidConfirmationRepository} sobre el repositorio Spring
 * Data {@link RaidConfirmationJpaRepository}: delega todas las operaciones y
 * conserva la semántica atómica de {@code insertIfAbsent}.
 */
@Component
public class RaidConfirmationRepositoryAdapter implements RaidConfirmationRepository {

    private final RaidConfirmationJpaRepository confirmationJpaRepository;

    public RaidConfirmationRepositoryAdapter(RaidConfirmationJpaRepository confirmationJpaRepository) {
        this.confirmationJpaRepository = confirmationJpaRepository;
    }

    @Override
    public List<RaidConfirmation> findByRaidIdIn(Collection<UUID> raidIds) {
        return confirmationJpaRepository.findByRaidIdIn(raidIds);
    }

    @Override
    public List<RaidConfirmation> findByRaidIdInAndUsername(Collection<UUID> raidIds, String username) {
        return confirmationJpaRepository.findByRaidIdInAndUsername(raidIds, username);
    }

    @Override
    public boolean existsByRaidIdAndUsername(UUID raidId, String username) {
        return confirmationJpaRepository.existsByRaidIdAndUsername(raidId, username);
    }

    @Override
    public long countByRaidId(UUID raidId) {
        return confirmationJpaRepository.countByRaidId(raidId);
    }

    @Override
    public long deleteByRaidIdAndUsername(UUID raidId, String username) {
        return confirmationJpaRepository.deleteByRaidIdAndUsername(raidId, username);
    }

    @Override
    public int insertIfAbsent(UUID raidId, String username, OffsetDateTime confirmedAt) {
        return confirmationJpaRepository.insertIfAbsent(raidId, username, confirmedAt);
    }

    @Override
    public long deleteByRaidTimeBefore(OffsetDateTime cutoff) {
        return confirmationJpaRepository.deleteByRaidTimeBefore(cutoff);
    }

    @Override
    public long deleteByRaidId(UUID raidId) {
        return confirmationJpaRepository.deleteByRaidId(raidId);
    }
}
