package com.raids.pkmn.pokemon.data;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import jakarta.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import com.raids.pkmn.pokemon.model.PokemonInfoRecord;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Carga el catálogo de Pokémon desde un archivo JSON en el classpath al arrancar la aplicación.
 */
@Component
public class PokemonDataLoader {

    private final ResourceLoader resourceLoader;
    private final ObjectMapper objectMapper;
    private final String resourceLocation;

    private List<PokemonInfoRecord> pokemons;

    @Autowired
    public PokemonDataLoader(ResourceLoader resourceLoader, ObjectMapper objectMapper,
                             @Value("${pokemon.data.resource:classpath:pokemons.json}") String resourceLocation) {
        this.resourceLoader = resourceLoader;
        this.objectMapper = objectMapper;
        this.resourceLocation = resourceLocation;
    }

    /**
     * Lee y deserializa el archivo JSON de Pokémon. Se ejecuta una sola vez al arrancar.
     */
    @PostConstruct
    void load() {
        Resource resource = resourceLoader.getResource(resourceLocation);
        try (InputStream inputStream = resource.getInputStream()) {
            List<PokemonInfoRecord> loaded = objectMapper.readValue(inputStream, new TypeReference<>() {
            });
            this.pokemons = List.copyOf(loaded);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo cargar el archivo de Pokémon: " + resourceLocation, e);
        }
    }

    public List<PokemonInfoRecord> getPokemons() {
        if (pokemons == null) {
            load();
        }
        return pokemons;
    }
}
