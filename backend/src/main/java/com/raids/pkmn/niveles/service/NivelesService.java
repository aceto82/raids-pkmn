package com.raids.pkmn.niveles.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.raids.pkmn.niveles.entity.Nivel;
import com.raids.pkmn.niveles.repository.NivelJpaRepository;

/**
 * Lógica de uso de niveles de incursión: consulta del catálogo activo
 * sobre la base de datos PostgreSQL (change migrate-gyms-to-postgres).
 */
@Service
public class NivelesService {

    /** Estado de un nivel activo en el catálogo. */
    private static final String ESTADO_ACTIVO = "A";

    private final NivelJpaRepository nivelRepository;

    public NivelesService(NivelJpaRepository nivelRepository) {
        this.nivelRepository = nivelRepository;
    }

    /**
     * Devuelve los niveles de incursión con estado activo, en el orden del catálogo.
     */
    public List<Nivel> getNiveles() {
        return nivelRepository.findByEstadoOrderByOrdenAsc(ESTADO_ACTIVO);
    }
}