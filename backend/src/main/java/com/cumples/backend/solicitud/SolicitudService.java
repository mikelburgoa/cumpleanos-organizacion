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

    @Transactional
    public void crear(NuevaSolicitudRequest r) {
        if (r.esBot()) {
            // Al bot le respondemos como si todo fuera bien, pero no guardamos nada
            log.info("Solicitud descartada por el campo trampa");
            return;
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
        // El aviso por email se envía cuando la transacción se confirma (ver AvisoNuevaSolicitud)
        eventos.publishEvent(new SolicitudCreadaEvent(guardada.getId(), guardada.getFechaEvento(), guardada.getFranja(),
                guardada.getNombre(), guardada.getEmail(), guardada.getTelefono(), guardada.getIdioma(), guardada.getMensaje(),
                guardada.getNinos(), guardada.getServicios(), guardada.getPrecioAproximado()));
        // No registramos datos personales en los logs (RGPD)
        log.info("Nueva solicitud para el {}", r.fecha());
    }

    private static String limpiar(String s) {
        if (s == null) return null;
        String t = s.strip();
        return t.isEmpty() ? null : t;
    }
}
