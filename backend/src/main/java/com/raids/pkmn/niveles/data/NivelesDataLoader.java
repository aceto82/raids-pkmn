package com.raids.pkmn.niveles.data;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import jakarta.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import com.raids.pkmn.niveles.model.NivelInfoRecord;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Carga el catálogo de niveles de incursión desde un archivo JSON en el classpath al arrancar la aplicación.
 */
@Component
public class NivelesDataLoader {

    private final ResourceLoader resourceLoader;
    private final ObjectMapper objectMapper;
    private final String resourceLocation;

    private List<NivelInfoRecord> niveles;

    @Autowired
    public NivelesDataLoader(ResourceLoader resourceLoader, ObjectMapper objectMapper,
                             @Value("${niveles.data.resource:classpath:niveles.json}") String resourceLocation) {
        this.resourceLoader = resourceLoader;
        this.objectMapper = objectMapper;
        this.resourceLocation = resourceLocation;
    }

    /**
     * Lee y deserializa el archivo JSON de niveles. Se ejecuta una sola vez al arrancar.
     */
    @PostConstruct
    void load() {
        Resource resource = resourceLoader.getResource(resourceLocation);
        try (InputStream inputStream = resource.getInputStream()) {
            List<NivelInfoRecord> loaded = objectMapper.readValue(inputStream, new TypeReference<>() {
            });
            this.niveles = List.copyOf(loaded);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo cargar el archivo de niveles: " + resourceLocation, e);
        }
    }

    public List<NivelInfoRecord> getNiveles() {
        if (niveles == null) {
            load();
        }
        return niveles;
    }
}
