package com.raids.pkmn.raid.adapter.in.web;

import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriComponentsBuilder;

import com.raids.pkmn.raid.application.RaidDetailView;
import com.raids.pkmn.raid.application.RaidReadService;
import com.raids.pkmn.security.SecurityProperties;

/**
 * Página de compartir con OpenGraph de una raid (change
 * add-public-raid-share-view): la URL que se difunde en WhatsApp, Discord o
 * Telegram. Los crawlers no ejecutan JavaScript, así que los metadatos se sirven
 * aquí como HTML estático y la página redirige a la vista pública de la SPA.
 *
 * <p>Reutiliza el caso de uso público de detalle, con la misma regla de 404: si la
 * raid no existe o ya no está activa no se generan metadatos.
 */
@Controller
@RequestMapping("/r")
public class RaidSharePageController {

    private final RaidReadService readService;
    private final SecurityProperties securityProperties;

    public RaidSharePageController(RaidReadService readService, SecurityProperties securityProperties) {
        this.readService = readService;
        this.securityProperties = securityProperties;
    }

    /**
     * Metadatos OpenGraph de la raid con redirección a su vista pública
     * ({@code {frontendOrigin}/raids/{id}}).
     */
    @GetMapping("/{id}")
    public ResponseEntity<String> sharePage(@PathVariable UUID id) {
        RaidDetailView view = readService.getPublicById(id);
        RaidResponse raid = RaidResponseAssembler.toResponse(view);
        String viewUrl = UriComponentsBuilder.fromUriString(securityProperties.resolvedFrontendOrigin())
                .path("/raids/{id}")
                .buildAndExpand(id.toString())
                .toUriString();
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(html(raid, viewUrl));
    }

    /** Construye el HTML con los metadatos; los valores se escapan para el atributo. */
    private static String html(RaidResponse raid, String viewUrl) {
        StringBuilder html = new StringBuilder("""
                <!doctype html>
                <html lang="es">
                <head>
                <meta charset="utf-8">
                <title>%s</title>
                <meta property="og:type" content="website">
                <meta property="og:title" content="%s">
                <meta property="og:description" content="%s">
                <meta property="og:url" content="%s">
                """.formatted(
                escape(raidTitle(raid)),
                escape(raidTitle(raid)),
                escape(raidDescription(raid)),
                escape(viewUrl)));

        String image = shareImage(raid);
        if (image != null) {
            html.append("""
                    <meta property="og:image" content="%s">
                    """.formatted(escape(image)));
        }

        html.append("""
                <meta http-equiv="refresh" content="0;url=%s">
                <link rel="canonical" href="%s">
                </head>
                <body>
                <p>Abriendo raid: <a href="%s">%s</a></p>
                </body>
                </html>
                """.formatted(escape(viewUrl), escape(viewUrl), escape(viewUrl), escape(raidTitle(raid))));
        return html.toString();
    }

    /** Título de la vista previa: el jefe y el gimnasio. */
    private static String raidTitle(RaidResponse raid) {
        String gymName = raid.gym() == null ? "" : raid.gym().name();
        return gymName.isEmpty() ? "Raid " + raid.bossName() : "Raid " + raid.bossName() + " en " + gymName;
    }

    /** Descripción de la vista previa: gimnasio, nivel, hora y conteo. */
    private static String raidDescription(RaidResponse raid) {
        StringBuilder description = new StringBuilder();
        if (raid.gym() != null) {
            description.append(raid.gym().name()).append(" - ").append(raid.gym().address());
        }
        if (raid.level() != null) {
            description.append(description.isEmpty() ? "" : " | ").append(raid.level().description());
        }
        description.append(description.isEmpty() ? "" : " | ")
                .append(raid.confirmedCount())
                .append(" confirmados");
        return description.toString();
    }

    /**
     * Imagen compartida: el sprite shiny si la raid lo es, si no el normal;
     * {@code null} cuando el jefe no tiene sprite en el catálogo (la página omite
     * {@code og:image} en vez de inventar una imagen).
     */
    private static String shareImage(RaidResponse raid) {
        RaidSprites sprites = raid.sprites();
        if (sprites == null) {
            return null;
        }
        return raid.bossShiny() && sprites.frontShiny() != null ? sprites.frontShiny() : sprites.frontDefault();
    }

    private static String escape(String value) {
        return HtmlUtils.htmlEscape(value);
    }
}
