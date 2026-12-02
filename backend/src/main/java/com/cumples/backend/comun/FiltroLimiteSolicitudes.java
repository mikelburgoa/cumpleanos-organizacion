package com.cumples.backend.comun;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UriUtils;

import com.cumples.backend.seguridad.RegistroSeguridad;
import com.cumples.backend.seguridad.TipoEvento;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Limita los envíos por IP en las rutas sensibles: el formulario público (spam) y el
 * login (fuerza bruta). Se ejecuta antes del controlador y de la validación, así que
 * también cuenta las peticiones basura. Responde 429 si se supera el límite.
 */
@Component
public class FiltroLimiteSolicitudes extends OncePerRequestFilter {

    private static final Map<String, String> RUTAS = Map.of(
            "/api/public/solicitudes", "solicitud",
            "/api/auth/login", "login",
            "/api/admin/cuenta/password", "password",
            "/api/auth/recuperar", "recuperar",
            "/api/auth/restablecer", "restablecer");

    private final LimitadorPeticiones limitador;
    private final IpCliente ipCliente;
    private final RegistroSeguridad seguridad;

    public FiltroLimiteSolicitudes(LimitadorPeticiones limitador, IpCliente ipCliente, RegistroSeguridad seguridad) {
        this.limitador = limitador;
        this.ipCliente = ipCliente;
        this.seguridad = seguridad;
    }

    private static final String PREFIJO_OPINION = "/api/public/opiniones/invitacion/";

    /** Qué acción limitar para esta petición, o null si no se limita. */
    static String accion(HttpServletRequest req) {
        if (!"POST".equals(req.getMethod())) return null;
        String ruta = rutaNormalizada(req);
        if (ruta.startsWith(PREFIJO_OPINION)) return "opinion";
        return RUTAS.get(ruta);
    }

    /**
     * La ruta tal como la entiende Spring al elegir el controlador: decodificada (%6c = l), sin
     * parámetros ";…", sin barras repetidas ni barra final. Si se comparase la ruta sin decodificar,
     * /api/auth/%6cogin se saltaría el límite pero llegaría igualmente al login.
     */
    public static String rutaNormalizada(HttpServletRequest req) {
        String ruta = req.getRequestURI();
        String contexto = req.getContextPath();
        if (contexto != null && !contexto.isEmpty() && ruta.startsWith(contexto)) ruta = ruta.substring(contexto.length());
        ruta = ruta.replaceAll(";[^/]*", "");
        try {
            ruta = UriUtils.decode(ruta, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return ruta; // codificación rota: Spring la rechazará igualmente
        }
        ruta = ruta.replaceAll("/{2,}", "/");
        if (ruta.length() > 1 && ruta.endsWith("/")) ruta = ruta.substring(0, ruta.length() - 1);
        return ruta;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        return accion(req) == null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain cadena)
            throws ServletException, IOException {
        String accion = accion(req);
        if (!limitador.permitir(accion, ipCliente.de(req))) {
            seguridad.evento(TipoEvento.LIMITE_SUPERADO, accion); // fuerza bruta o spam: queda registrado con la IP
            res.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            res.setHeader("Retry-After", String.valueOf(LimitadorPeticiones.VENTANA.toSeconds()));
            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
            res.getWriter().write("{\"error\":\"demasiadas_peticiones\"}");
            return;
        }
        cadena.doFilter(req, res);
    }
}
