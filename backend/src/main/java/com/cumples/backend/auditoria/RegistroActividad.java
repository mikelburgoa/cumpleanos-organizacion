package com.cumples.backend.auditoria;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.cumples.backend.comun.IpCliente;

/**
 * Registro de actividad del panel: accesos (también los fallidos), cambios de contraseña y
 * cada cambio sobre solicitudes, opiniones, fotos, calendario y contenido de la web.
 * <ul>
 *   <li>Se guarda en su propia transacción: queda anotado aunque la acción falle después
 *       (por ejemplo, un intento de acceso con contraseña incorrecta).</li>
 *   <li>Si el registro falla, la acción sigue adelante: nunca bloquea el panel.</li>
 *   <li>El detalle lleva solo ids y estados, no nombres: así no conserva datos personales de
 *       las familias más allá de su anonimización. Todo se borra a los 12 meses.</li>
 * </ul>
 */
@Service
public class RegistroActividad {

    static final Duration CONSERVACION = Duration.ofDays(365);
    private static final Logger log = LoggerFactory.getLogger(RegistroActividad.class);

    private final ActividadRepository actividades;
    private final IpCliente ipCliente;
    private final Clock reloj;

    public RegistroActividad(ActividadRepository actividades, IpCliente ipCliente, Clock reloj) {
        this.actividades = actividades;
        this.ipCliente = ipCliente;
        this.reloj = reloj;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(Long adminId, String accion, String detalle) {
        try {
            actividades.save(new Actividad(Instant.now(reloj), adminId, accion, recortar(detalle), ipActual()));
        } catch (RuntimeException e) {
            log.error("No se pudo anotar la actividad {}: {}", accion, e.getMessage());
        }
    }

    public void registrar(Jwt jwt, String accion, String detalle) {
        registrar(jwt == null ? null : Long.valueOf(jwt.getSubject()), accion, detalle);
    }

    @Transactional(readOnly = true)
    public List<ActividadDto> recientes(int limite) {
        return actividades.findAllByOrderByMomentoDesc(Limit.of(Math.min(Math.max(limite, 1), 300)))
                .stream().map(ActividadDto::de).toList();
    }

    @Scheduled(cron = "0 30 4 * * *", zone = "Europe/Madrid")
    @Transactional
    public void limpiar() {
        int n = actividades.borrarAnterioresA(Instant.now(reloj).minus(CONSERVACION));
        if (n > 0) log.info("Registro de actividad: {} entradas de hace más de 12 meses borradas", n);
    }

    private String ipActual() {
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes a
                ? ipCliente.de(a.getRequest()) : null;
    }

    private static String recortar(String s) {
        if (s == null) return null;
        String limpio = s.replaceAll("[\\r\\n\\t]", " ").strip(); // sin saltos de línea: no se pueden falsear entradas
        return limpio.length() > 300 ? limpio.substring(0, 300) : limpio;
    }

    public record ActividadDto(Long id, Instant momento, String accion, String detalle, String ip) {
        static ActividadDto de(Actividad a) {
            return new ActividadDto(a.getId(), a.getMomento(), a.getAccion(), a.getDetalle(), a.getIp());
        }
    }
}
