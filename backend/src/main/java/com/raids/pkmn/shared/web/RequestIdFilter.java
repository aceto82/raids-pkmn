package com.raids.pkmn.shared.web;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Asigna un identificador de correlación a cada petición HTTP
 * (change add-backend-observability, spec backend-observability): el
 * {@code requestId} viaja en el header {@code X-Request-Id} de la respuesta y
 * queda en el MDC durante el procesamiento, de modo que cada log emitido por la
 * petición lleva el mismo identificador (los logs estructurados de consola lo
 * incluyen como campo {@code requestId}).
 *
 * <p>Si la petición trae un {@code X-Request-Id} válido se reusa (un proxy
 * intermedio o el cliente pueden correlacionar ya sus propios identificadores);
 * si falta o es inválido se genera uno. La validez se acota a un charset seguro
 * (alfanuméricos, {@code . _ -}, 1-128 caracteres) para que el valor no pueda
 * inyectar saltos de línea ni controles en los logs ni en el header de
 * respuesta.
 *
 * <p>El orden ({@code -300}) coloca el filtro antes que {@code ReturnUrlFilter}
 * ({@code -200}) y que la cadena de seguridad de Spring Security ({@code -100}),
 * de modo que las peticiones rechazadas por autorización (401/302) también
 * quedan correlacionadas.
 *
 * <p>El MDC se limpia en {@code finally}: imprescindible con virtual threads,
 * donde el mismo carrier puede atender peticiones sucesivas y un {@code requestId}
 * residual contaminaría los logs de la petición siguiente.
 */
@Component
@Order(-300)
public class RequestIdFilter extends OncePerRequestFilter {

    /** Header de correlación reflejado en la respuesta (y leído de la petición). */
    public static final String HEADER_NAME = "X-Request-Id";

    /** Clave del MDC bajo la que queda el identificador durante la petición. */
    public static final String MDC_KEY = "requestId";

    /** Charset acotado: sin espacios, saltos de línea ni caracteres de control. */
    private static final Pattern VALID_REQUEST_ID = Pattern.compile("[a-zA-Z0-9._-]{1,128}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws IOException, ServletException {
        String requestId = resolveRequestId(request.getHeader(HEADER_NAME));
        response.setHeader(HEADER_NAME, requestId);
        MDC.put(MDC_KEY, requestId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_KEY);
        }
    }

    private static String resolveRequestId(String headerValue) {
        if (headerValue != null && VALID_REQUEST_ID.matcher(headerValue).matches()) {
            return headerValue;
        }
        return UUID.randomUUID().toString();
    }
}
