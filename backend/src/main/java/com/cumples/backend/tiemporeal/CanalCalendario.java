package com.cumples.backend.tiemporeal;

import java.time.Duration;
import java.util.function.Supplier;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.cumples.backend.calendario.CalendarioCambiadoEvent;
import com.cumples.backend.solicitud.SolicitudesCambiadasEvent;

/**
 * Avisos en directo al calendario público: cuando un día se bloquea o se libera (por ejemplo, la
 * organizadora cancela una fiesta), las páginas de presupuesto abiertas reciben «calendario» con el
 * mes (AAAA-MM) y lo vuelven a pedir. Cuando una solicitud cambia o se elimina, reciben «solicitudes»
 * (sin datos) y la que tenga un recibo guardado comprueba si su día sigue pendiente.
 * <p>
 * Es público (sin sesión), así que está limitado: {@value #MAX_POR_IP} conexiones por IP y
 * {@value #MAX_CONEXIONES} en total; cada una dura como mucho {@code DURACION} y el navegador
 * reconecta solo. Enviar avisos no toca la base de datos.
 */
@Component
public class CanalCalendario extends CanalSse {

    static final int MAX_CONEXIONES = 200;
    static final int MAX_POR_IP = 3;
    static final Duration DURACION = Duration.ofMinutes(15);

    public CanalCalendario() {
        this(() -> new SseEmitter(DURACION.toMillis()));
    }

    CanalCalendario(Supplier<SseEmitter> fabrica) {
        super(fabrica, MAX_CONEXIONES, MAX_POR_IP);
    }

    public SseEmitter suscribir(String ip) {
        return abrir(ip);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void alCambiarCalendario(CalendarioCambiadoEvent evento) {
        difundir("calendario", evento.mes().toString());
    }

    /** Una solicitud cambió o se eliminó: las páginas con un recibo guardado comprueban si su día sigue pendiente. */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void alCambiarSolicitudes(SolicitudesCambiadasEvent evento) {
        difundir("solicitudes", "cambio");
    }
}
