package com.raids.pkmn.raid.repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.raids.pkmn.raid.entity.Raid;

/**
 * Repositorio Spring Data de raids (change add-raid-persistence-and-realtime).
 */
public interface RaidJpaRepository extends JpaRepository<Raid, UUID> {

    /**
     * Raids activas: cuya hora establecida más la ventana de 20 minutos es
     * posterior a {@code cutoff} (el servicio pasa {@code now - 20min}).
     */
    List<Raid> findByRaidTimeAfter(OffsetDateTime cutoff);

    /**
     * Raids cuya hora establecida ocurrió antes de {@code cutoff} (limpieza de
     * retención de 24 horas). El servicio elimina primero sus confirmaciones y
     * después las raids, de forma portable entre motores.
     */
    List<Raid> findByRaidTimeBefore(OffsetDateTime cutoff);
}