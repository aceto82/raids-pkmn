package com.raids.pkmn.shared.web;

/**
 * Límites compartidos de paginación de la API
 * (change harden-pagination-and-exception-handling).
 */
public final class Pagination {

    /** Tope máximo de elementos por página; un {@code size} mayor se recorta a este valor. */
    public static final int MAX_PAGE_SIZE = 100;

    private Pagination() {
    }
}
