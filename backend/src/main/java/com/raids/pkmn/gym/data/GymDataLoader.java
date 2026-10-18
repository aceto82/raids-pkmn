package com.raids.pkmn.gym.data;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import jakarta.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import com.raids.pkmn.gym.model.GymInfoRecord;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Carga el catálogo de gimnasios desde un archivo JSON en el classpath al arrancar la aplicación.
 */
@Component
public class GymDataLoader {

    private final ResourceLoader resourceLoader;
    private final ObjectMapper objectMapper;
    private final String resourceLocation;

    private List<GymInfoRecord> gyms;

    @Autowired
    public GymDataLoader(ResourceLoader resourceLoader, ObjectMapper objectMapper,
                         @Value("${gym.data.resource:classpath:gyms.json}") String resourceLocation) {
        this.resourceLoader = resourceLoader;
        this.objectMapper = objectMapper;
        this.resourceLocation = resourceLocation;
    }

    /**
     * Lee y deserializa el archivo JSON de gimnasios. Se ejecuta una sola vez al arrancar.
     */
    @PostConstruct
    void load() {
        Resource resource = resourceLoader.getResource(resourceLocation);
        try (InputStream inputStream = resource.getInputStream()) {
            List<GymInfoRecord> loaded = objectMapper.readValue(inputStream, new TypeReference<>() {
            });
            this.gyms = List.copyOf(loaded);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo cargar el archivo de gimnasios: " + resourceLocation, e);
        }
    }

    public List<GymInfoRecord> getGyms() {
        if (gyms == null) {
            load();
        }
        return gyms;
    }
}