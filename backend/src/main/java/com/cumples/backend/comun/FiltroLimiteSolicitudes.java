package com.cumples.backend.comun;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Se ejecuta antes que el controlador y que la validación, así también cuenta
 * los envíos basura de un bot. Responde 429 si se supera el límite.
 */
@Component
public class FiltroLimiteSolicitudes extends OncePerRequestFilter {

    private final LimitadorPeticiones limitador;

    public FiltroLimiteSolicitudes(LimitadorPeticiones limitador) {
        this.limitador = limitador;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        return !("POST".equals(req.getMethod()) && "/api/public/solicitudes".equals(req.getRequestURI()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain cadena)
            throws ServletException, IOException {
        // getRemoteAddr() ya tiene en cuenta X-Forwarded-For gracias a
        // server.forward-headers-strategy (ver application.properties)
        if (!limitador.permitir("solicitud", req.getRemoteAddr())) {
            res.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            res.setHeader("Retry-After", String.valueOf(LimitadorPeticiones.VENTANA.toSeconds()));
            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
            res.getWriter().write("{\"error\":\"demasiadas_peticiones\"}");
            return;
        }
        cadena.doFilter(req, res);
    }
}
