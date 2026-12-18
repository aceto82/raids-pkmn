package com.raids.pkmn.raid.web;

import java.security.Principal;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
import jakarta.validation.constraints.Min;

import org.springframework.validation.annotation.Validated;

import com.raids.pkmn.raid.response.RaidPageResponse;
import com.raids.pkmn.raid.response.RaidResponse;
import com.raids.pkmn.shared.web.Pagination;
import com.raids.pkmn.raid.service.RaidEventStreamRegistry;
import com.raids.pkmn.raid.service.RaidService;

/**
 * API REST de las raids convocadas (change add-raid-persistence-and-realtime).
 *
 * Todos los endpoints requieren una sesión autenticada de Keycloak. El stream
 * SSE difunde en tiempo real la creación de raids, los cambios de asistencia y
 * los borrados a todos los clientes conectados.
 */
@Validated
@RestController
@RequestMapping("/api/v1/raids")
public class RaidController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final RaidService raidService;
    private final RaidEventStreamRegistry eventStream;

    public RaidController(RaidService raidService, RaidEventStreamRegistry eventStream) {
        this.raidService = raidService;
        this.eventStream = eventStream;
    }

    /**
     * Raids activas (hora establecida + 20 minutos posterior a ahora) paginadas
     * en servidor, con el conteo de confirmados y el indicador de confirmación
     * del usuario actual. El tamaño de página se recorta a
     * {@link Pagination#MAX_PAGE_SIZE} y los parámetros negativos se rechazan
     * con 400 (change unify-naming-and-harden-raids).
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public RaidPageResponse listActive(
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) @Min(0) int size,
            Principal principal) {
        return raidService.listActive(principal.getName(), page, Math.min(size, Pagination.MAX_PAGE_SIZE));
    }

    /**
     * Publica una raid. La hora se valida contra el reloj del servidor: debe
     * estar entre ahora y ahora+3h (400 si queda fuera de la ventana). El cuerpo
     * se valida con Bean Validation antes de invocar al servicio (400 si algún
     * campo incumple sus restricciones).
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public ResponseEntity<RaidResponse> create(@Valid @RequestBody RaidCreateRequest request, Principal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(raidService.create(request, principal.getName()));
    }

    /**
     * Confirma la asistencia del usuario a una raid activa (idempotente por
     * usuario). 404 si la raid no existe o ya no está activa.
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/{id}/confirm")
    public RaidResponse confirm(@PathVariable UUID id, Principal principal) {
        return raidService.confirm(id, principal.getName());
    }

    /**
     * Quita la confirmación de asistencia del usuario (idempotente). 404 si la
     * raid no existe o ya no está activa.
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{id}/confirm")
    public RaidResponse unconfirm(@PathVariable UUID id, Principal principal) {
        return raidService.unconfirm(id, principal.getName());
    }

    /**
     * Elimina una raid y sus confirmaciones. Solo el creador puede eliminarla
     * (403 para los demás). 204 si se eliminó.
     */
    @PreAuthorize("isAuthenticated()")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id, Principal principal) {
        raidService.delete(id, principal.getName());
        return ResponseEntity.noContent().build();
    }

    /**
     * Stream de eventos SSE (raid_created, raid_attendance_changed,
     * raid_deleted). La reconexión la gestiona el cliente (EventSource nativo).
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        return eventStream.subscribe();
    }
}