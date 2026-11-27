package com.cumples.backend.admin;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.cumples.backend.solicitud.EstadoSolicitud;
import com.cumples.backend.solicitud.Solicitud;
import com.cumples.backend.solicitud.SolicitudRepository;

/**
 * Cada mañana:
 * <ol>
 *   <li>Las fiestas confirmadas cuya fecha ya pasó se marcan como realizadas.</li>
 *   <li>Si hay fiestas realizadas (de los últimos 30 días) a las que aún no se ha pedido opinión,
 *       manda a la organizadora un email recordándoselo. Cada fiesta se avisa una sola vez.</li>
 * </ol>
 * Si un día el servidor no está encendido a esa hora, al día siguiente se recupera lo pendiente.
 */
@Component
public class RecordatorioOpiniones {

    static final int DIAS_MAXIMOS = 30;
    private static final Logger log = LoggerFactory.getLogger(RecordatorioOpiniones.class);

    public record Fiesta(LocalDate fecha, String nombre) { }
    public record OpinionesPendientes(List<Fiesta> fiestas) { }
    public record Resultado(int marcadasRealizadas, int avisadas) { }

    private final SolicitudRepository solicitudes;
    private final ApplicationEventPublisher eventos;
    private final Clock reloj;

    public RecordatorioOpiniones(SolicitudRepository solicitudes, ApplicationEventPublisher eventos, Clock reloj) {
        this.solicitudes = solicitudes;
        this.eventos = eventos;
        this.reloj = reloj;
    }

    @Scheduled(cron = "0 0 10 * * *", zone = "Europe/Madrid")
    @Transactional
    public Resultado ejecutar() {
        LocalDate hoy = LocalDate.now(reloj);
        Instant ahora = Instant.now(reloj);

        List<Solicitud> pasadas = solicitudes.findByEstadoAndFechaEventoBefore(EstadoSolicitud.CONFIRMADA, hoy);
        pasadas.forEach(s -> s.cambiarEstado(EstadoSolicitud.REALIZADA)); // el día sigue ocupado en el calendario

        List<Solicitud> pendientes = solicitudes.pendientesDeAvisoOpinion(hoy, hoy.minusDays(DIAS_MAXIMOS));
        if (!pendientes.isEmpty()) {
            pendientes.forEach(s -> s.marcarAvisoOpinion(ahora));
            eventos.publishEvent(new OpinionesPendientes(
                    pendientes.stream().map(s -> new Fiesta(s.getFechaEvento(), s.getNombre())).toList()));
        }
        log.info("Recordatorio de opiniones: {} fiestas pasadas a realizadas, {} pendientes de pedir opinión",
                pasadas.size(), pendientes.size());
        return new Resultado(pasadas.size(), pendientes.size());
    }
}
