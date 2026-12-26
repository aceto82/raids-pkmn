package com.raids.pkmn.shared.pagination;

import java.util.List;

/**
 * Página de resultados propia de la capa de aplicación: los puertos de salida
 * devuelven esta forma en lugar de {@code org.springframework.data.domain.Page},
 * de modo que la aplicación no conozca tipos de Spring Data. Cada adapter de
 * salida traduce la paginación de su fuente (Spring Data o corte en memoria) a
 * esta representación mediante {@link #of}.
 *
 * @param content       elementos de la página solicitada
 * @param page         número de página (base 0)
 * @param size         tamaño de página solicitado
 * @param totalElements total de elementos de la consulta completa
 * @param totalPages    total de páginas para el tamaño solicitado
 * @param <T>           tipo de elemento
 */
public record Page<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    /** Crea una página a partir de sus componentes, sin depender de tipos de infraestructura. */
    public static <T> Page<T> of(List<T> content, int page, int size, long totalElements, int totalPages) {
        return new Page<>(content, page, size, totalElements, totalPages);
    }
}
