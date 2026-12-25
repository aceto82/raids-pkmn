package com.raids.pkmn.pokemon.adapter.out.catalog;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración tipada del catálogo de Pokémon (change introduce-configuration-properties).
 *
 * <p>Bindea {@code pokemon.*} desde {@code application.yml} (fuente única de los
 * defaults: {@code connect-timeout} y {@code read-timeout} se bindean automáticamente
 * a {@link Duration}). Si faltara una clave obligatoria, el bind da {@code null} y el
 * loader falla de forma visible al arrancar (fail-fast: un catálogo sin recurso es un
 * error de configuración).
 *
 * @param api endpoint y parámetros de la PokeAPI
 * @param data recursos empaquetados del snapshot del catálogo
 */
@ConfigurationProperties(prefix = "pokemon")
public record PokemonProperties(Api api, Data data) {

    /**
     * @param baseUrl base de la PokeAPI (ej. {@code https://pokeapi.co/api/v2})
     * @param pageSize tamaño de página de los listados de la PokeAPI
     * @param connectTimeout timeout de conexión del {@code RestClient} de la PokeAPI
     * @param readTimeout timeout de lectura del {@code RestClient} de la PokeAPI
     * @param refreshEnabled si el refresco desde la PokeAPI se activa: gobierna tanto el
     *     refresco inicial tras el arranque como el periódico (en tests se desactiva para
     *     que el contexto sea hermético)
     * @param refreshInterval intervalo entre refrescos periódicos del catálogo
     * @param maxAttempts intentos por ciclo de refresco ante fallos transitorios
     * @param initialBackoff espera inicial entre intentos; se duplica en cada reintento
     */
    public record Api(String baseUrl, int pageSize, Duration connectTimeout, Duration readTimeout,
            boolean refreshEnabled, Duration refreshInterval, int maxAttempts, Duration initialBackoff) {
    }

    /**
     * @param resource recurso del snapshot de Pokémon (ej. {@code classpath:pokemons.json})
     * @param typesResource recurso del snapshot de tipos (ej. {@code classpath:pokemon-types.json})
     */
    public record Data(String resource, String typesResource) {
    }
}
