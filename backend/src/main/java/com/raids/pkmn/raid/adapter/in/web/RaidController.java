package com.raids.pkmn.raid.adapter.in.web;

import java.security.Principal;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;

import org.springframework.validation.annotation.Validated;

import com.raids.pkmn.raid.adapter.in.web.RaidPageResponse;
import com.raids.pkmn.raid.adapter.in.web.RaidResponse;
import com.raids.pkmn.shared.web.NearbyFilterValidator;
import com.raids.pkmn.shared.web.Pagination;
import com.raids.pkmn.raid.application.RaidCreateCommand;
import com.raids.pkmn.raid.application.port.out.RaidEventStream;
import com.raids.pkmn.raid.application.RaidReadService;
import com.raids.pkmn.raid.application.RaidWriteService;

/**
 * API REST de las raids convocadas (change add-raid-persistence-and-realtime).
 *
 * Todos los endpoints requieren una sesión autenticada de Keycloak, salvo el
 * detalle público por id ({@code GET /{id}}), pensado para la vista compartible
 * sin sesión (change add-public-raid-share-view). El stream SSE difunde en tiempo
 * real la creación de raids, los cambios de asistencia y los borrados a todos los
 * clientes conectados.
 */
@Validated
@RestController
@RequestMapping("/api/v1/raids")
public class RaidController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final RaidWriteService writeService;
    private final RaidReadService readService;
    private final RaidEventStream eventStream;

    public RaidController(RaidWriteService writeService, RaidReadService readService,
                          RaidEventStream eventStream) {
        this.writeService = writeService;
        this.readService = readService;
        this.eventStream = eventStream;
    }

    /**
     * Raids activas (hora establecida + 20 minutos posterior a ahora) paginadas
     * en servidor, con el conteo de confirmados y el indicador de confirmación
     * del usuario actual. El tamaño de página se recorta a
     * {@link Pagination#MAX_PAGE_SIZE} y los parámetros inválidos (página
     * negativa o tamaño menor que 1) se rechazan con 400 (change
     * unify-naming-and-harden-raids, reject-zero-page-size).
     *
     * Además acepta el filtro opcional de cercanía {@code lat}, {@code lng} y
     * {@code radiusKm} (change add-geolocation-distance-filter): los tres son
     * all-or-nothing, el radio solo admite 10, 25, 40 y 55 y las coordenadas se
     * acotan a [-90, 90] y [-180, 180]; cualquier violación responde 400. Con el
     * filtro activo se ignora {@code city}, las raids se ordenan por cercanía al
     * gimnasio y cada una trae {@code distanceKm}.
     */
    @GetMapping
    public RaidPageResponse listActive(
            @RequestParam(name = "city", required = false) String city,
            @RequestParam(name = "lat", required = false) @DecimalMin("-90") @DecimalMax("90") Double lat,
            @RequestParam(name = "lng", required = false) @DecimalMin("-180") @DecimalMax("180") Double lng,
            @RequestParam(name = "radiusKm", required = false) Integer radiusKm,
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) @Min(1) int size,
            Principal principal) {
        NearbyFilterValidator.validate(lat, lng, radiusKm);
        if (lat != null) {
            return RaidResponseAssembler.toPageResponse(readService.listActiveNearby(
                    principal.getName(), lat, lng, radiusKm, page, Math.min(size, Pagination.MAX_PAGE_SIZE)));
        }
        return RaidResponseAssembler.toPageResponse(readService.listActive(
                principal.getName(), city, page, Math.min(size, Pagination.MAX_PAGE_SIZE)));
    }

    /**
     * Detalle público de una raid por id (change add-public-raid-share-view):
     * accesible sin sesión, con los indicadores del usuario actual en falso
     * ({@code confirmedByMe=false} y {@code canDelete=false}). 404 si la raid no
     * existe o ya no está activa, igual que las operaciones sobre una raid.
     */
    @GetMapping("/{id}")
    public RaidResponse getById(@PathVariable UUID id) {
        return RaidResponseAssembler.toResponse(readService.getPublicById(id));
    }

    /**
     * Publica una raid. La hora se valida contra el reloj del servidor: debe
     * estar entre ahora y ahora+3h (400 si queda fuera de la ventana). El cuerpo
     * se valida con Bean Validation antes de invocar al servicio (400 si algún
     * campo incumple sus restricciones).
     */
    @PostMapping
    public ResponseEntity<RaidResponse> create(@Valid @RequestBody RaidCreateRequest request, Principal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(RaidResponseAssembler.toResponse(writeService.create(toCommand(request), principal.getName())));
    }

    /**
     * Confirma la asistencia del usuario a una raid activa (idempotente por
     * usuario). 404 si la raid no existe o ya no está activa.
     */
    @PostMapping("/{id}/confirm")
    public RaidResponse confirm(@PathVariable UUID id, Principal principal) {
        return RaidResponseAssembler.toResponse(writeService.confirm(id, principal.getName()));
    }

    /**
     * Quita la confirmación de asistencia del usuario (idempotente). 404 si la
     * raid no existe o ya no está activa.
     */
    @DeleteMapping("/{id}/confirm")
    public RaidResponse unconfirm(@PathVariable UUID id, Principal principal) {
        return RaidResponseAssembler.toResponse(writeService.unconfirm(id, principal.getName()));
    }

    /**
     * Elimina una raid y sus confirmaciones. Solo el creador puede eliminarla
     * (403 para los demás). 204 si se eliminó.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id, Principal principal) {
        writeService.delete(id, principal.getName());
        return ResponseEntity.noContent().build();
    }

    /**
     * Stream de eventos SSE (raid_created, raid_attendance_changed,
     * raid_deleted). La reconexión la gestiona el cliente (EventSource nativo).
     * Si ya se alcanzó el límite global de suscriptores (design D4 del change
     * harden-sse-broadcast-backpressure), la apertura se rechaza con 503 y el
     * EventSource reintenta con su backoff.
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> stream() {
        SseEmitter emitter = new SseEmitter(0L);
        if (!eventStream.subscribe(new SseEmitterSink(emitter))) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
        return ResponseEntity.ok(emitter);
    }

    /** Mapeo campo a campo del DTO web ya validado al comando del caso de uso. */
    private static RaidCreateCommand toCommand(RaidCreateRequest request) {
        return new RaidCreateCommand(
                request.gymId(),
                request.bossId(),
                request.bossName(),
                request.bossTypes(),
                request.bossShiny(),
                request.bossDark(),
                request.levelId(),
                request.gymColor(),
                request.weatherBoosted(),
                request.round(),
                request.initialConfirmed(),
                request.raidTime());
    }
}
