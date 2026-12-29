package com.raids.pkmn.pokemon.adapter.out.catalog;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.raids.pkmn.pokemon.domain.Pokemon;
import com.raids.pkmn.pokemon.domain.PokemonSprites;

/**
 * Cliente HTTP de la PokeAPI para el catálogo de Pokémon
 * (change extract-pokeapi-client): único responsable de hablar con la API externa.
 * {@link #fetchCatalog()} ejecuta el ciclo completo — listado paginado de Pokémon,
 * inversión de los endpoints de tipos y mapeo al dominio — con reintentos y backoff
 * exponencial. El estado en memoria (snapshot empaquetado y catálogo vigente) y los
 * disparadores del refresco siguen en {@link PokemonDataLoader}.
 */
@Component
public class PokeApiClient {

    private static final Logger log = LoggerFactory.getLogger(PokeApiClient.class);

    private static final String SPRITES_BASE_URL =
            "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/";
    private static final Pattern POKEMON_URL_ID = Pattern.compile("/pokemon/(\\d+)/?$");

    /** Tamaño de página fijo del listado de tipos (design D4: los 21 tipos actuales caben). */
    private static final int TYPE_PAGE_SIZE = 100;

    private final RestClient restClient;
    private final int pageSize;
    private final int maxAttempts;
    private final Duration initialBackoff;

    @Autowired
    public PokeApiClient(PokemonProperties properties) {
        this(properties, buildRestClient(properties.api().baseUrl(), properties.api().connectTimeout(),
                properties.api().readTimeout()));
    }

    /**
     * Constructor para tests: permite inyectar un {@link RestClient} ya construido (por
     * ejemplo, enlazado a un MockRestServiceServer).
     */
    public PokeApiClient(PokemonProperties properties, RestClient restClient) {
        this.restClient = restClient;
        this.pageSize = properties.api().pageSize();
        // Sin clamp defensivo: la validación de PokemonProperties (@Min(1)) garantiza
        // maxAttempts >= 1 en el bind de Spring (change harden-configuration-properties-validation).
        this.maxAttempts = properties.api().maxAttempts();
        this.initialBackoff = properties.api().initialBackoff();
    }

    private static RestClient buildRestClient(String baseUrl, Duration connectTimeout, Duration readTimeout) {
        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(connectTimeout).build());
        requestFactory.setReadTimeout(readTimeout);
        return RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
    }

    /**
     * Obtiene el catálogo completo de la PokeAPI: listado paginado de {@code /pokemon},
     * inversión de los endpoints de {@code /type} y mapeo al dominio (tipos y sprites).
     * Reintenta el ciclo completo ante fallos transitorios con backoff exponencial; al
     * agotar los intentos relanza la última excepción y nunca devuelve un catálogo parcial,
     * de modo que quien conserve el estado anterior sea el llamador. La espera entre
     * intentos es interrumpible: si el hilo es interrumpido se restaura su flag y el ciclo
     * se aborta. El cliente es reentrante: no asume exclusión (la guarda anti-solape vive
     * en {@link PokemonDataLoader}).
     */
    public List<Pokemon> fetchCatalog() {
        Duration backoff = initialBackoff;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return fetchCatalogOnce();
            } catch (RuntimeException e) {
                if (attempt == maxAttempts) {
                    throw e;
                }
                log.warn("Fallo al obtener el catálogo de la PokeAPI (intento {}/{}): {}; "
                        + "se reintenta en {} ms", attempt, maxAttempts, e.getMessage(), backoff.toMillis());
                if (!sleepInterruptibly(backoff)) {
                    throw new IllegalStateException(
                            "Obtención del catálogo interrumpida durante la espera entre intentos", e);
                }
                backoff = backoff.multipliedBy(2);
            }
        }
        // Inalcanzable: maxAttempts >= 1 (validado en PokemonProperties), así que el
        // primer intento retorna o relanza.
        throw new IllegalStateException("No se pudo obtener el catálogo de la PokeAPI");
    }

    /**
     * Un ciclo completo sin reintentos: todo o nada (design D2) — el listado y la
     * inversión de {@code /type} se obtienen enteros y solo entonces se mapean los
     * {@link Pokemon}; un listado o un mapa de tipos vacíos se consideran fallo del ciclo.
     */
    private List<Pokemon> fetchCatalogOnce() {
        List<PokeApiRef> refs = fetchPokemonRefs();
        Map<Long, List<String>> typesById = fetchTypesFromPokeApi();
        return refs.stream().map(ref -> toPokemon(ref, typesById)).toList();
    }

    /** Espera interrumpible entre intentos; {@code false} si el hilo fue interrumpido. */
    private static boolean sleepInterruptibly(Duration backoff) {
        try {
            Thread.sleep(backoff);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Obtiene el listado paginado de Pokémon desde {@code /pokemon} (referencias
     * nombre+URL). Un listado vacío se considera fallo del ciclo.
     */
    private List<PokeApiRef> fetchPokemonRefs() {
        List<PokeApiRef> result = new ArrayList<>();
        int offset = 0;
        while (true) {
            PokeApiPage page = restClient.get()
                    .uri("/pokemon?limit={limit}&offset={offset}", pageSize, offset)
                    .retrieve()
                    .body(PokeApiPage.class);
            if (page == null || page.results() == null || page.results().isEmpty()) {
                break;
            }
            result.addAll(page.results());
            if (page.next() == null) {
                break;
            }
            offset += page.results().size();
        }
        if (result.isEmpty()) {
            throw new IllegalStateException("La PokeAPI devolvió un catálogo vacío");
        }
        return List.copyOf(result);
    }

    /**
     * Construye el mapa id→tipos invirtiendo los endpoints de tipos de la PokeAPI
     * (change refresh-pokemon-types-from-pokeapi): lista los tipos ({@code GET /type})
     * y consulta cada uno ({@code GET /type/{name}}) para invertir la pertenencia
     * {@code pokemon[]}, ordenando los tipos de cada Pokémon por su {@code slot}.
     * Un mapa vacío se considera fallo del ciclo (design D3): se lanza
     * {@link IllegalStateException} para que el refresco reintente el ciclo completo.
     */
    private Map<Long, List<String>> fetchTypesFromPokeApi() {
        Map<Long, List<PokeApiTypeSlot>> slotsById = new HashMap<>();
        int offset = 0;
        while (true) {
            PokeApiTypePage page = restClient.get()
                    .uri("/type?limit={limit}&offset={offset}", TYPE_PAGE_SIZE, offset)
                    .retrieve()
                    .body(PokeApiTypePage.class);
            if (page == null || page.results() == null || page.results().isEmpty()) {
                break;
            }
            for (PokeApiRef typeRef : page.results()) {
                PokeApiTypeDetail detail = restClient.get()
                        .uri("/type/{name}", typeRef.name())
                        .retrieve()
                        .body(PokeApiTypeDetail.class);
                if (detail == null || detail.pokemon() == null) {
                    continue;
                }
                for (PokeApiTypeMember member : detail.pokemon()) {
                    Long id = extractId(member.pokemon().url());
                    slotsById.computeIfAbsent(id, key -> new ArrayList<>())
                            .add(new PokeApiTypeSlot(member.slot(), typeRef.name()));
                }
            }
            if (page.next() == null) {
                break;
            }
            offset += page.results().size();
        }
        if (slotsById.isEmpty()) {
            throw new IllegalStateException("La PokeAPI no devolvió tipos de Pokémon");
        }
        Map<Long, List<String>> typesById = new HashMap<>();
        slotsById.forEach((id, slots) -> typesById.put(id, slots.stream()
                .sorted(Comparator.comparingInt(PokeApiTypeSlot::slot))
                .map(PokeApiTypeSlot::typeName)
                .toList()));
        return Map.copyOf(typesById);
    }

    /** Mapea una referencia de la PokeAPI al dominio, derivando sprites desde su id. */
    private Pokemon toPokemon(PokeApiRef ref, Map<Long, List<String>> typesById) {
        Long id = extractId(ref.url());
        String frontDefault = SPRITES_BASE_URL + id + ".png";
        String frontShiny = SPRITES_BASE_URL + "shiny/" + id + ".png";
        List<String> types = typesById.getOrDefault(id, List.of());
        return new Pokemon(id, ref.name(), types, frontDefault, new PokemonSprites(frontDefault, frontShiny));
    }

    private static Long extractId(String url) {
        Matcher matcher = POKEMON_URL_ID.matcher(url);
        if (!matcher.find()) {
            throw new IllegalStateException("URL de Pokémon inesperada en la PokeAPI: " + url);
        }
        return Long.valueOf(matcher.group(1));
    }

    record PokeApiPage(String next, List<PokeApiRef> results) {
    }

    record PokeApiRef(String name, String url) {
    }

    record PokeApiTypePage(String next, List<PokeApiRef> results) {
    }

    /** Detalle de un tipo: pertenencia {@code pokemon[]} con el {@code slot} de cada Pokémon. */
    record PokeApiTypeDetail(List<PokeApiTypeMember> pokemon) {
    }

    record PokeApiTypeMember(PokeApiRef pokemon, int slot) {
    }

    /** Par (slot, nombre de tipo) acumulado en la inversión de {@code /type/*}; se ordena por slot. */
    private record PokeApiTypeSlot(int slot, String typeName) {
    }
}
