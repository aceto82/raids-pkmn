package com.raids.pkmn.shared.config;

import java.util.Map;

import org.springdoc.core.customizers.GlobalOpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.ProblemDetail;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;

/**
 * Documentación OpenAPI de los errores de la API (change
 * add-openapi-and-problem-detail, spec {@code api-documentation}): el contrato
 * de error es {@code ProblemDetail} (RFC 9457) en toda la API, así que todas las
 * operaciones documentan la forma estándar de error con la superficie de códigos
 * que la API produce realmente (400, 401, 403, 404, 409, 429 y 500).
 *
 * <p>El esquema {@code ProblemDetail} se registra en {@code components} desde el
 * tipo de Spring Framework (swagger-core), sin mantener una definición paralela.
 */
@Configuration
public class OpenApiConfig {

    private static final Map<Integer, String> ERROR_RESPONSES = Map.of(
            400, "Petición no válida (validación o parámetros)",
            401, "No autenticado",
            403, "Acceso denegado",
            404, "Recurso no encontrado",
            409, "Conflicto de estado",
            429, "Demasiadas solicitudes",
            500, "Error interno del servidor");

    @Bean
    GlobalOpenApiCustomizer problemDetailErrorResponses() {
        Map<String, Schema> problemDetailSchemas =
                ModelConverters.getInstance().readAll(ProblemDetail.class);
        return openApi -> {
            Components components = openApi.getComponents();
            if (components == null) {
                components = new Components();
                openApi.setComponents(components);
            }
            problemDetailSchemas.forEach(components::addSchemas);
            if (openApi.getPaths() == null) {
                return;
            }
            openApi.getPaths().forEach((path, pathItem) -> pathItem.readOperations().forEach(operation -> {
                ApiResponses responses = operation.getResponses() == null
                        ? new ApiResponses()
                        : operation.getResponses();
                ERROR_RESPONSES.forEach((status, description) -> {
                    if (!responses.containsKey(String.valueOf(status))) {
                        responses.addApiResponse(String.valueOf(status),
                                new ApiResponse()
                                        .description(description)
                                        .content(new Content()
                                                .addMediaType("application/json",
                                                        new MediaType()
                                                                .schema(new Schema().$ref(
                                                                        "#/components/schemas/ProblemDetail")))));
                    }
                });
                operation.setResponses(responses);
            }));
        };
    }
}
