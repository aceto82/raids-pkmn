package com.raids.pkmn.gym.application;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.raids.pkmn.gym.application.port.out.GymRepository;
import com.raids.pkmn.gym.domain.GpsCoordinates;
import com.raids.pkmn.gym.domain.Gym;
import com.raids.pkmn.gym.domain.exception.GymNotFoundException;

/**
 * Caso de uso de lectura de gimnasios: búsqueda paginada por ciudad y
 * búsqueda de texto, y consulta de detalle por UUID. El catálogo es solo de
 * lectura (sembrado por Flyway), por lo que no hay servicio de escritura ni
 * comandos. Traduce el dominio a views de aplicación; no conoce tipos de
 * Spring Data, JPA ni web.
 */
@Service
public class GymReadService {

    private final GymRepository gymRepository;

    public GymReadService(GymRepository gymRepository) {
        this.gymRepository = gymRepository;
    }

    /**
     * Gimnasios paginados, con filtrado opcional por ciudad (coincidencia exacta)
     * y búsqueda opcional de texto sobre nombre y dirección (case-insensitive).
     * Ambos filtros son combinables.
     */
    public GymPage<GymView> search(String city, String search, int page, int size) {
        GymPage<Gym> result = gymRepository.search(city, search, page, size);
        return new GymPage<>(
                result.content().stream().map(GymReadService::toView).toList(),
                result.page(), result.size(), result.totalElements(), result.totalPages());
    }

    /**
     * Gimnasio por su UUID.
     *
     * @throws GymNotFoundException si no existe un gimnasio con ese UUID.
     */
    public GymView getGym(UUID id) {
        return findById(id).orElseThrow(() -> new GymNotFoundException(id));
    }

    /** Gimnasio por su UUID, si existe. */
    public Optional<GymView> findById(UUID id) {
        return gymRepository.findById(id).map(GymReadService::toView);
    }

    /**
     * Gimnasios con los ids dados, indexados por su id. Los ids inexistentes
     * no aparecen en el mapa.
     */
    public Map<UUID, GymView> findAllByIds(Collection<UUID> ids) {
        return gymRepository.findAllByIds(ids).entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> toView(entry.getValue())));
    }

    /** Indica si existe un gimnasio con el identificador dado. */
    public boolean exists(UUID id) {
        return gymRepository.exists(id);
    }

    /** Ciudades distintas presentes en el catálogo, ordenadas alfabéticamente. */
    public List<String> listCities() {
        return gymRepository.findCities();
    }

    /** Identificadores de los gimnasios de la ciudad dada (coincidencia exacta). */
    public List<UUID> findIdsByCity(String city) {
        return gymRepository.findIdsByCity(city);
    }

    private static GymView toView(Gym gym) {
        return new GymView(gym.getId(), gym.getName(), gym.getAddress(), gym.getCity(),
                new GpsCoordinates(gym.getLatitude(), gym.getLongitude()));
    }
}
