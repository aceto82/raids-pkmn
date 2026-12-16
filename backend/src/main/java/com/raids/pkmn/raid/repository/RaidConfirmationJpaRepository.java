package com.raids.pkmn.raid.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.raids.pkmn.raid.entity.RaidConfirmation;
import com.raids.pkmn.raid.entity.RaidConfirmationId;

/**
 * Repositorio Spring Data de confirmaciones de asistencia
 * (change add-raid-persistence-and-realtime).
 */
public interface RaidConfirmationJpaRepository extends JpaRepository<RaidConfirmation, RaidConfirmationId> {

    /** Confirmaciones de un conjunto de raids (agregación de conteos en el servicio). */
    List<RaidConfirmation> findByRaidIdIn(Collection<UUID> raidIds);

    /** Confirmaciones de un usuario dentro de un conjunto de raids (marcar "yo confirmé"). */
    List<RaidConfirmation> findByRaidIdInAndUsername(Collection<UUID> raidIds, String username);

    boolean existsByRaidIdAndUsername(UUID raidId, String username);

    /** Cantidad de confirmaciones de una raid (suman sobre initial_confirmed). */
    long countByRaidId(UUID raidId);

    /** Quita la confirmación de un usuario en una raid; idempotente si no existía. */
    long deleteByRaidIdAndUsername(UUID raidId, String username);

    /** Elimina todas las confirmaciones de un conjunto de raids (limpieza programada). */
    long deleteByRaidIdIn(Collection<UUID> raidIds);

    /** Elimina todas las confirmaciones de una raid (borrado por el creador). */
    long deleteByRaidId(UUID raidId);
}