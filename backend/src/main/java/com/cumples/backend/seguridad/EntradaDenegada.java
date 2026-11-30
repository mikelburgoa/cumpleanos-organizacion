package com.cumples.backend.seguridad;

import java.io.IOException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import com.cumples.backend.comun.FiltroLimiteSolicitudes;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Lo que hace Spring Security al rechazar una petición (401/403), más un evento de seguridad:
 * <ul>
 *   <li>Token caducado → TOKEN_CADUCADO (normal: la sesión dura 8 horas).</li>
 *   <li>Token con firma o formato no válidos → TOKEN_FALSO (alguien intenta colarse).</li>
 *   <li>Sin token, cualquier ruta cerrada (/wp-admin, /.env, /api/admin…) → RUTA_NO_PERMITIDA.</li>
 * </ul>
 * La respuesta al cliente es la de siempre (la estándar de Spring), sin pistas.
 */
@Component
public class EntradaDenegada implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final RegistroSeguridad registro;
    private final BearerTokenAuthenticationEntryPoint entrada = new BearerTokenAuthenticationEntryPoint();
    private final BearerTokenAccessDeniedHandler denegado = new BearerTokenAccessDeniedHandler();

    public EntradaDenegada(RegistroSeguridad registro) {
        this.registro = registro;
    }

    @Override
    public void commence(HttpServletRequest req, HttpServletResponse res, AuthenticationException ex)
            throws IOException, ServletException {
        String ruta = FiltroLimiteSolicitudes.rutaNormalizada(req);
        String auth = req.getHeader("Authorization");
        TipoEvento tipo = clasificar(ruta, auth != null && auth.regionMatches(true, 0, "Bearer ", 0, 7), ex.getMessage());
        registro.evento(tipo, req.getMethod() + " " + ruta);
        entrada.commence(req, res, ex);
    }

    @Override
    public void handle(HttpServletRequest req, HttpServletResponse res, AccessDeniedException ex)
            throws IOException, ServletException {
        registro.evento(TipoEvento.RUTA_NO_PERMITIDA, req.getMethod() + " " + FiltroLimiteSolicitudes.rutaNormalizada(req) + " (con sesión)");
        denegado.handle(req, res, ex);
    }

    static TipoEvento clasificar(String ruta, boolean conToken, String motivo) {
        if (conToken) {
            return motivo != null && motivo.toLowerCase().contains("expired") ? TipoEvento.TOKEN_CADUCADO : TipoEvento.TOKEN_FALSO;
        }
        return TipoEvento.RUTA_NO_PERMITIDA;
    }
}
