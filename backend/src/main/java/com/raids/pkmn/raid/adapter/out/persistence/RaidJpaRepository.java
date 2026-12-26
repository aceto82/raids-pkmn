package com.raids.pkmn.raid.adapter.out.persistence;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

import com.raids.pkmn.raid.domain.Raid;

/**
 * Repositorio Spring Data de raids (change add-raid-persistence-and-realtime).
 */
public interface RaidJpaRepository extends JpaRepository<Raid, UUID> {

    /**
     * Raids activas paginadas: cuya hora establecida más la ventana de 20
     * minutos es posterior a {@code cutoff} (el servicio pasa {@code now - 20min}).
     * Ordenadas por {@code raid_time} ascendente y, en empate, por {@code id},
     * para que la paginación sea determinista (change unify-naming-and-harden-raids).
     */
    @Query("select r from Raid r where r.raidTime > :cutoff order by r.raidTime asc, r.id asc")
    Page<Raid> findByRaidTimeAfter(@Param("cutoff") OffsetDateTime cutoff, Pageable pageable);

    /**
     * Como {@link #findByRaidTimeAfter}, restringido a los gimnasios dados
     * (filtrado por ciudad resuelto en {@code GymDirectory} antes de paginar).
     */
    @Query("select r from Raid r where r.raidTime > :cutoff and r.gymId in :gymIds "
            + "order by r.raidTime asc, r.id asc")
    Page<Raid> findByRaidTimeAfterAndGymIdIn(@Param("cutoff") OffsetDateTime cutoff,
                                             @Param("gymIds") Collection<UUID> gymIds,
                                             Pageable pageable);

    /**
     * Raids activas de los gimnasios dados, sin paginar (el filtro de cercanía
     * ordena por distancia y pagina en la aplicación).
     */
    List<Raid> findAllByRaidTimeAfterAndGymIdIn(OffsetDateTime cutoff, Collection<UUID> gymIds);

    /**
     * Número de raids activas del usuario {@code createdBy} (hora establecida
     * posterior a {@code cutoff}), para el límite de publicación por usuario
     * (change unify-naming-and-harden-raids).
     */
    long countByCreatedByAndRaidTimeAfter(String createdBy, OffsetDateTime cutoff);

    /**
     * Elimina las raids cuya hora establecida ocurrió antes de {@code cutoff}
     * (limpieza de retención de 24 horas, change fix-cleanup-expired-unbounded-load).
     * El servicio elimina primero las confirmaciones de esas raids y después las
     * raids, de forma portable entre motores. El borrado se resuelve en la base
     * de datos: la aplicación no materializa las raids ni sus identificadores.
     */
    @Modifying
    @Query("delete from Raid r where r.raidTime < :cutoff")
    long deleteByRaidTimeBefore(@Param("cutoff") OffsetDateTime cutoff);
}