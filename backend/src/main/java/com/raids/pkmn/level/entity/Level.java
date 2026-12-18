package com.raids.pkmn.level.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entidad JPA de un nivel de incursión de Pokémon GO (change migrate-gyms-to-postgres).
 *
 * El identificador UUID lo asigna la migración Flyway de seed (valores fijos y
 * estables); la aplicación no escribe en la base de datos. {@code order} preserva el
 * orden del catálogo original (Gimnasios.xlsx) y no se expone en la API.
 *
 * La base de datos conserva los nombres físicos en español (tabla {@code nivel} y
 * columnas {@code descripcion}, {@code icono}, {@code estado}, {@code orden}); los
 * nombres Java y JSON están en inglés (change unify-naming-and-harden-raids) y se
 * mapean explícitamente con {@code @Column}.
 */
@Entity
@Table(name = "nivel")
public class Level {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "descripcion", nullable = false)
    private String description;

    @Column(name = "icono", nullable = false)
    private String icon;

    @Column(name = "estado", nullable = false, length = 1)
    private String status;

    @Column(name = "orden", nullable = false)
    private int order;

    protected Level() {
        // Requerido por JPA.
    }

    public Level(UUID id, String description, String icon, String status, int order) {
        this.id = id;
        this.description = description;
        this.icon = icon;
        this.status = status;
        this.order = order;
    }

    public UUID getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public String getIcon() {
        return icon;
    }

    public String getStatus() {
        return status;
    }

    public int getOrder() {
        return order;
    }
}