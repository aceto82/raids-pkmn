package com.raids.pkmn.niveles.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.raids.pkmn.niveles.data.NivelesDataLoader;
import com.raids.pkmn.niveles.model.NivelInfoRecord;

/**
 * Lógica de uso de niveles de incursión: consulta del catálogo disponible.
 */
@Service
public class NivelesService {

    private final NivelesDataLoader nivelesDataLoader;

    public NivelesService(NivelesDataLoader nivelesDataLoader) {
        this.nivelesDataLoader = nivelesDataLoader;
    }

    /**
     * Devuelve la lista de niveles de incursión disponibles.
     */
    public List<NivelInfoRecord> getNiveles() {
        return nivelesDataLoader.getNiveles();
    }
}
