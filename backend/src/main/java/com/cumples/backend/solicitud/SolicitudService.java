package com.cumples.backend.solicitud;

import java.time.Clock;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cumples.backend.calendario.DisponibilidadService;
import com.cumples.backend.comun.ConflictoException;
import com.cumples.backend.comun.PeticionInvalidaException;
import com.cumples.backend.opinion.TokenInvitacion;

/**
 * Alta de solicitudes desde el formulario público.
 * <ol>
 *   <li>Si el campo trampa viene relleno (bot), responde como si todo fuera bien pero no guarda nada.</li>
 *   <li>Comprueba que la fecha está en rango (400) y libre (409).</li>
 *   <li>Guarda los datos y recalcula el presupuesto orientativo con las tarifas del servidor.</li>
 *   <li>Publica {@link SolicitudCreadaEvent}: el email a la organizadora sale al confirmarse la transacción.</li>
 * </ol>
 * Una solicitud nueva no bloquea el día: solo lo bloquea al confirmarla en el panel.
 */
@Service
public class SolicitudService {

    private static final Logger log = LoggerFactory.getLogger(SolicitudService.class);

    private final SolicitudRepository solicitudes;
    private final DisponibilidadService disponibilidad;
    private final Clock reloj;
    private final ApplicationEventPublisher eventos;
    private final com.cumples.backend.contenido.ContenidoService contenido;

    public SolicitudService(SolicitudRepository solicitudes, DisponibilidadService disponibilidad, Clock reloj,
                            ApplicationEventPublisher eventos, com.cumples.backend.contenido.ContenidoService contenido) {
        this.contenido = contenido;
        this.solicitudes = solicitudes;
        this.disponibilidad = disponibilidad;
        this.reloj = reloj;
        this.eventos = eventos;
    }

    /**
     * Guarda la solicitud y devuelve el recibo para la familia: un código aleatorio de 256 bits del que
     * aquí solo se guarda el hash. Al bot también se le da uno (falso) para que no note nada.
     */
    @Transactional
    public String crear(NuevaSolicitudRequest r) {
        if (r.esBot()) {
            // Al bot le respondemos como si todo fuera bien, pero no guardamos nada
            log.info("Solicitud descartada por el campo trampa");
            return TokenInvitacion.nuevo();
        }
        if (!disponibilidad.mesPermitido(java.time.YearMonth.from(r.fecha()))) {
            throw new PeticionInvalidaException("fecha_fuera_de_rango");
        }
        if (!disponibilidad.estaLibre(r.fecha())) {
            throw new ConflictoException("dia_ocupado");
        }
        Solicitud guardada = solicitudes.save(new Solicitud(
                r.fecha(),
                r.franja(),
                limpiar(r.mensaje()),
                limpiar(r.nombre()),
                limpiar(r.email()),
                limpiar(r.telefono()),
                r.idioma() == null ? "es" : r.idioma(),
                Instant.now(reloj)));
        // El precio se calcula aquí con las tarifas guardadas: nunca nos fiamos de un precio que mande el navegador
        var presupuesto = contenido.estimar(r.franja(), r.ninos(), r.servicios());
        guardada.fijarPresupuesto(presupuesto.ninos(), presupuesto.servicios(), presupuesto.precio());
        String recibo = TokenInvitacion.nuevo();
        guardada.fijarRecibo(TokenInvitacion.hash(recibo));
        // El aviso por email se envía cuando la transacción se confirma (ver AvisoNuevaSolicitud)
        eventos.publishEvent(new SolicitudCreadaEvent(guardada.getId(), guardada.getFechaEvento(), guardada.getFranja(),
                guardada.getNombre(), guardada.getEmail(), guardada.getTelefono(), guardada.getIdioma(), guardada.getMensaje(),
                guardada.getNinos(), guardada.getServicios(), guardada.getPrecioAproximado()));
        // No registramos datos personales en los logs (RGPD)
        log.info("Nueva solicitud para el {}", r.fecha());
        return recibo;
    }

    /**
     * ¿Sigue en pie la solicitud de este recibo? Sí mientras no se descarte ni se elimine.
     * Solo responde sí o no: nadie puede sacar datos con un recibo, y adivinar uno es imposible.
     */
    @Transactional(readOnly = true)
    public boolean estadoRecibo(String recibo) {
        if (!TokenInvitacion.formatoValido(recibo)) return false;
        return solicitudes.findByReciboHash(TokenInvitacion.hash(recibo))
                .map(s -> s.getEstado() != EstadoSolicitud.DESCARTADA)
                .orElse(false);
    }

    private static String limpiar(String s) {
        if (s == null) return null;
        String t = s.strip();
        return t.isEmpty() ? null : t;
    }
}
