package com.cumples.backend.seguridad;

import java.io.IOException;
import java.util.concurrent.ThreadLocalRandom;

import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.cumples.backend.comun.IpCliente;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Lo primero que se ejecuta en cada petición: guarda en el contexto del log (MDC) un id de
 * petición y la IP real del visitante. Así TODAS las líneas de log que provoque esa petición
 * (también las de Spring Security o de un error inesperado) llevan quién y cuál, y se pueden
 * reconstruir los pasos de un incidente buscando por IP o por id.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class FiltroContextoLog extends OncePerRequestFilter {

    public static final String IP = "ip";
    public static final String PETICION = "peticion";

    private final IpCliente ipCliente;

    public FiltroContextoLog(IpCliente ipCliente) {
        this.ipCliente = ipCliente;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain cadena)
            throws ServletException, IOException {
        MDC.put(PETICION, String.format("%08x", ThreadLocalRandom.current().nextInt())); // 8 caracteres, p. ej. 3f9a0c21
        String ip = ipLimpia(ipCliente.de(req));
        if (ip != null) MDC.put(IP, ip);
        try {
            cadena.doFilter(req, res);
        } finally {
            MDC.remove(PETICION);
            MDC.remove(IP);
        }
    }

    /** Solo caracteres de una IP (v4 o v6) y como mucho 64: nadie puede meter texto en los logs por la cabecera. */
    static String ipLimpia(String ip) {
        if (ip == null) return null;
        String limpia = ip.replaceAll("[^0-9A-Fa-f:.]", "");
        if (limpia.isEmpty()) return null;
        return limpia.length() > 64 ? limpia.substring(0, 64) : limpia;
    }
}
