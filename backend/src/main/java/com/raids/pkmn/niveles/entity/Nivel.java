package com.raids.pkmn.niveles.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entidad JPA de un nivel de incursión de Pokémon GO (change migrate-gyms-to-postgres).
 *
 * El identificador UUID lo asigna la migración Flyway de seed (valores fijos y
 * estables); la aplicación no escribe en la base de datos. `orden` preserva el
 * orden del catálogo original (Gimnasios.xlsx) y no se expone en la API.
 */
@Entity
@Table(name = "nivel")
public class Nivel {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "descripcion", nullable = false)
    private String descripcion;

    @Column(name = "icono", nullable = false)
    private String icono;

    @Column(name = "estado", nullable = false, length = 1)
    private String estado;

    @Column(name = "orden", nullable = false)
    private int orden;

    protected Nivel() {
        // Requerido por JPA.
    }

    public Nivel(UUID id, String descripcion, String icono, String estado, int orden) {
        this.id = id;
        this.descripcion = descripcion;
        this.icono = icono;
        this.estado = estado;
        this.orden = orden;
    }

    public UUID getId() {
        return id;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getIcono() {
        return icono;
    }

    public String getEstado() {
        return estado;
    }

    public int getOrden() {
        return orden;
    }
}