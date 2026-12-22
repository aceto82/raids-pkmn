package com.raids.pkmn.gym.application;

import java.util.List;

/**
 * Página de resultados propia de la capa de aplicación: los puertos de
 * salida devuelven esta forma en lugar de
 * {@code org.springframework.data.domain.Page}, de modo que la aplicación no
 * conozca tipos de Spring Data. El adapter de persistencia traduce la
 * {@code Page} de Spring Data a esta representación.
 *
 * @param content       elementos de la página solicitada
 * @param page         número de página (base 0)
 * @param size         tamaño de página solicitado
 * @param totalElements total de elementos de la consulta completa
 * @param totalPages    total de páginas para el tamaño solicitado
 * @param <T>           tipo de elemento
 */
public record GymPage<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
}
