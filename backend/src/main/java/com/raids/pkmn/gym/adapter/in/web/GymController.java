package com.raids.pkmn.gym.adapter.in.web;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.raids.pkmn.gym.application.ChangeGymStatusCommand;
import com.raids.pkmn.gym.application.CreateGymCommand;
import com.raids.pkmn.gym.application.GymReadService;
import com.raids.pkmn.gym.application.GymWriteService;
import com.raids.pkmn.gym.application.UpdateGymCommand;
import com.raids.pkmn.shared.web.NearbyFilterValidator;
import com.raids.pkmn.shared.web.Pagination;

/**
 * API REST de consulta de gimnasios de Pokémon GO.
 */
@Validated
@RestController
@RequestMapping("/api/v1/gyms")
public class GymController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final GymReadService gymReadService;
    private final GymWriteService gymWriteService;

    public GymController(GymReadService gymReadService, GymWriteService gymWriteService) {
        this.gymReadService = gymReadService;
        this.gymWriteService = gymWriteService;
    }

    /**
     * Lista gimnasios con paginación, filtrado opcional por ciudad y búsqueda
     * opcional de texto sobre nombre y dirección (change paginate-gyms-list).
     * El tamaño de página se recorta a {@link Pagination#MAX_PAGE_SIZE} y los
     * parámetros inválidos (página negativa o tamaño menor que 1) se rechazan
     * con 400 (change harden-pagination-and-exception-handling,
     * reject-zero-page-size).
     *
     * Además acepta el filtro opcional de cercanía {@code lat}, {@code lng} y
     * {@code radiusKm} (change add-geolocation-distance-filter): los tres son
     * all-or-nothing, el radio solo admite 10, 25, 40 y 55 y las coordenadas
     * se acotan a [-90, 90] y [-180, 180]; cualquier violación responde 400.
     * Con el filtro activo se ignora {@code city}, los gimnasios se ordenan por
     * cercanía y cada uno trae {@code distanceKm}.
     */
    @GetMapping
    public GymPageResponse listGyms(
            @RequestParam(name = "city", required = false) String city,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "lat", required = false) @DecimalMin("-90") @DecimalMax("90") Double lat,
            @RequestParam(name = "lng", required = false) @DecimalMin("-180") @DecimalMax("180") Double lng,
            @RequestParam(name = "radiusKm", required = false) Integer radiusKm,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) @Min(1) int size) {

        NearbyFilterValidator.validate(lat, lng, radiusKm);
        if (lat != null) {
            return GymResponseAssembler.toPageResponse(gymReadService.searchNearby(
                    lat, lng, radiusKm, search, page, Math.min(size, Pagination.MAX_PAGE_SIZE)));
        }
        return GymResponseAssembler.toPageResponse(
                gymReadService.search(city, search, page, Math.min(size, Pagination.MAX_PAGE_SIZE)));
    }

    /**
     * Ciudades distintas presentes en el catálogo de gimnasios, ordenadas
     * alfabéticamente. El segmento literal {@code cities} no colisiona con
     * {@code /{id}}: el id es un UUID tipado y Spring prioriza el literal.
     */
    @GetMapping("/cities")
    public List<String> listCities() {
        return gymReadService.listCities();
    }

    /**
     * Devuelve el detalle de un gimnasio por su UUID (solo {@code ACTIVO}).
     */
    @GetMapping("/{id}")
    public GymResponse getGym(@PathVariable UUID id) {
        return GymResponseAssembler.toResponse(gymReadService.getGym(id));
    }

    /** Crea un gimnasio en estado {@code PENDIENTE} (cuota: 20 por día). */
    @PostMapping
    public ResponseEntity<GymResponse> createGym(@Valid @RequestBody CreateGymRequest request,
                                                 Principal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(GymResponseAssembler.toResponse(
                gymWriteService.create(toCommand(request), principal.getName())));
    }

    /**
     * Gimnasios creados por el usuario autenticado, en cualquier estado, con los
     * filtros opcionales combinables mediante AND: {@code city} (coincidencia
     * exacta) y {@code search} (coincidencia parcial sin distinguir mayúsculas
     * sobre nombre y dirección). La paginación se valida igual que el listado
     * público: {@code page} negativo o {@code size} menor que 1 responden 400 y
     * un {@code size} mayor se recorta al tope. El orden es {@code createdAt}
     * descendente con desempate por {@code id}.
     */
    @GetMapping("/mine")
    public GymPageResponse myGyms(
            @RequestParam(name = "city", required = false) String city,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) @Min(1) int size,
            Principal principal) {
        return GymResponseAssembler.toPageResponse(gymReadService.searchMyGyms(
                principal.getName(), city, search, page, Math.min(size, Pagination.MAX_PAGE_SIZE)));
    }

    /**
     * Ciudades distintas de los gimnasios creados por el usuario autenticado,
     * sin importar su estado, ordenadas alfabéticamente. A diferencia del
     * catálogo público ({@code /cities}, solo {@code ACTIVO}) y del de
     * administración ({@code /admin/cities}, todos los usuarios), cubre solo
     * los gimnasios propios.
     */
    @GetMapping("/mine/cities")
    public List<String> myCities(Principal principal) {
        return gymReadService.listMyCities(principal.getName());
    }

    /**
     * Gimnasios paginados para la vista de administración, con los filtros
     * opcionales combinables mediante AND: {@code status} (ausente = todos los
     * estados), {@code city} (coincidencia exacta) y {@code search} (coincidencia
     * parcial sin distinguir mayúsculas sobre nombre y dirección). La paginación
     * se valida igual que el listado público: {@code page} negativo o {@code size}
     * menor que 1 responden 400 y un {@code size} mayor se recorta al tope.
     * Con {@code /mine} antes que {@code /{id}} no hay colisión: el segmento
     * literal tiene prioridad.
     */
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @GetMapping("/admin")
    public GymPageResponse listForAdmin(
            @RequestParam(name = "status", required = false) com.raids.pkmn.gym.domain.GymStatus status,
            @RequestParam(name = "city", required = false) String city,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) @Min(1) int size) {
        return GymResponseAssembler.toPageResponse(
                gymReadService.searchAdmin(status, city, search, page, Math.min(size, Pagination.MAX_PAGE_SIZE)));
    }

    /**
     * Ciudades distintas de todos los gimnasios persistidos, sin importar su
     * estado, ordenadas alfabéticamente. A diferencia del catálogo público
     * ({@code /cities}), que solo cubre {@code ACTIVO}, esta vía permite filtrar
     * por cualquier ciudad presente en la cola de moderación.
     */
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @GetMapping("/admin/cities")
    public List<String> listAdminCities() {
        return gymReadService.listAdminCities();
    }

    /**
     * Gimnasio por su UUID en cualquier estado (vía de administración).
     * El formulario de edición lo usa para precargarse por id: el listado
     * paginado {@code /admin} ya no trae el catálogo completo. Sin colisión
     * con {@code /admin/cities}: el segmento literal tiene prioridad.
     */
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @GetMapping("/admin/{id}")
    public GymResponse getGymForAdmin(@PathVariable UUID id) {
        return GymResponseAssembler.toResponse(gymReadService.getGymForAdmin(id));
    }

    /** Cambia el estado de un gimnasio (administración). */
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PutMapping("/{id}/status")
    public GymResponse changeStatus(@PathVariable UUID id,
                                    @Valid @RequestBody ChangeGymStatusRequest request) {
        return GymResponseAssembler.toResponse(
                gymWriteService.changeStatus(id, new ChangeGymStatusCommand(request.status())));
    }

    /** Edita los campos de un gimnasio (administración). */
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    @PutMapping("/{id}")
    public GymResponse updateGym(@PathVariable UUID id, @Valid @RequestBody UpdateGymRequest request) {
        return GymResponseAssembler.toResponse(gymWriteService.update(id, toCommand(request)));
    }

    private static CreateGymCommand toCommand(CreateGymRequest request) {
        return new CreateGymCommand(request.name(), request.address(), request.city(),
                request.latitude(), request.longitude());
    }

    private static UpdateGymCommand toCommand(UpdateGymRequest request) {
        return new UpdateGymCommand(request.name(), request.address(), request.city(),
                request.latitude(), request.longitude());
    }
}
