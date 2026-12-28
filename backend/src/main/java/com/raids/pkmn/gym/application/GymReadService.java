package com.raids.pkmn.gym.application;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.raids.pkmn.gym.application.port.out.GymRepository;
import com.raids.pkmn.gym.domain.GpsCoordinates;
import com.raids.pkmn.gym.domain.Gym;
import com.raids.pkmn.gym.domain.GymStatus;
import com.raids.pkmn.gym.domain.exception.GymNotFoundException;
import com.raids.pkmn.shared.geo.GeoDistance;
import com.raids.pkmn.shared.pagination.Page;

/**
 * Caso de uso de lectura de gimnasios: búsqueda paginada por ciudad y
 * búsqueda de texto, y consulta de detalle por UUID. La lectura pública solo
 * expone gimnasios {@code ACTIVO}; además provee vías por dueño y por
 * administrador. Traduce el dominio a views de aplicación; no conoce tipos de
 * Spring Data, JPA ni web.
 */
@Service
@Transactional(readOnly = true)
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
    public Page<GymView> search(String city, String search, int page, int size) {
        Page<Gym> result = gymRepository.search(city, search, page, size);
        return Page.of(
                result.content().stream().map(GymReadService::toView).toList(),
                result.page(), result.size(), result.totalElements(), result.totalPages());
    }

    /**
     * Gimnasios paginados a distancia Haversine menor o igual a {@code radiusKm}
     * km del punto {@code (lat, lng)}, ordenados por cercanía (el repositorio
     * aplica filtro y orden antes de paginar). Búsqueda de texto opcional sobre
     * nombre y dirección. Cada vista incluye {@code distanceKm} con la distancia
     * redondeada a 1 decimal.
     */
    public Page<GymView> searchNearby(double lat, double lng, int radiusKm, String search, int page, int size) {
        Page<Gym> result = gymRepository.searchNearby(lat, lng, radiusKm, search, page, size);
        return Page.of(
                result.content().stream().map(gym -> toView(gym, lat, lng)).toList(),
                result.page(), result.size(), result.totalElements(), result.totalPages());
    }

    /** Identificadores de los gimnasios a distancia Haversine menor o igual a {@code radiusKm} km del punto. */
    public List<UUID> findIdsWithinRadius(double lat, double lng, int radiusKm) {
        return gymRepository.findIdsWithinRadius(lat, lng, radiusKm);
    }

    /**
     * Gimnasio por su UUID (solo {@code ACTIVO}).
     *
     * @throws GymNotFoundException si no existe un gimnasio activo con ese UUID.
     */
    public GymView getGym(UUID id) {
        return findById(id).orElseThrow(() -> new GymNotFoundException(id));
    }

    /**
     * Gimnasios creados por el usuario dado, en cualquier estado, con los
     * filtros opcionales combinables: ciudad exacta y búsqueda de texto sobre
     * nombre y dirección. La paginación la aplica el puerto; aquí solo se
     * traduce el dominio a views.
     */
    public Page<GymView> searchMyGyms(String createdBy, String city, String search, int page, int size) {
        Page<Gym> result = gymRepository.searchMyGyms(createdBy, city, search, page, size);
        return Page.of(
                result.content().stream().map(GymReadService::toView).toList(),
                result.page(), result.size(), result.totalElements(), result.totalPages());
    }

    /** Gimnasio por su UUID, en cualquier estado (vía de administración). */
    public GymView getGymForAdmin(UUID id) {
        return gymRepository.findByIdForAdmin(id).map(GymReadService::toView)
                .orElseThrow(() -> new GymNotFoundException(id));
    }

    /** Gimnasios con el estado dado (vía de administración). */
    public List<GymView> findAllByStatus(GymStatus status) {
        return gymRepository.findAllByStatus(status).stream()
                .map(GymReadService::toView).toList();
    }

    /**
     * Gimnasios paginados para la vista de administración, con los filtros
     * opcionales combinables: estado (nulo = todos), ciudad exacta y búsqueda
     * de texto sobre nombre y dirección. La paginación la aplica el puerto;
     * aquí solo se traduce el dominio a views.
     */
    public Page<GymView> searchAdmin(GymStatus status, String city, String search, int page, int size) {
        Page<Gym> result = gymRepository.searchAdmin(status, city, search, page, size);
        return Page.of(
                result.content().stream().map(GymReadService::toView).toList(),
                result.page(), result.size(), result.totalElements(), result.totalPages());
    }

    /** Ciudades distintas de todos los gimnasios, sin importar su estado, ordenadas alfabéticamente. */
    public List<String> listAdminCities() {
        return gymRepository.findAllCities();
    }

    /** Ciudades distintas de los gimnasios creados por el usuario dado, en cualquier estado, ordenadas alfabéticamente. */
    public List<String> listMyCities(String createdBy) {
        return gymRepository.findCitiesByCreatedBy(createdBy);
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
                new GpsCoordinates(gym.getLatitude(), gym.getLongitude()), null,
                gym.getStatus(), gym.getCreatedBy(), gym.getCreatedAt());
    }

    /** Vista con la distancia Haversine al punto del filtro de cercanía (1 decimal). */
    private static GymView toView(Gym gym, double lat, double lng) {
        GymView view = toView(gym);
        double kilometers = GeoDistance.kilometersBetween(lat, lng, gym.getLatitude(), gym.getLongitude());
        return new GymView(view.id(), view.name(), view.address(), view.city(), view.coordinates(),
                GeoDistance.roundToTenths(kilometers), view.status(), view.createdBy(), view.createdAt());
    }
}
