package com.cumples.backend.tiemporeal;

import java.time.Duration;
import java.util.function.Supplier;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.cumples.backend.solicitud.SolicitudCreadaEvent;

/**
 * Avisos en directo al panel: cuando llega una solicitud, cada panel abierto recibe el evento
 * «solicitud» y vuelve a pedir la lista con su token.
 * <ul>
 *   <li>El aviso no lleva datos personales: solo el tipo. Los datos viajan por la API normal.</li>
 *   <li>Cada conexión dura como mucho {@code DURACION}; el panel reconecta solo y así se vuelve a
 *       comprobar el token (una sesión caducada o cerrada no se queda escuchando).</li>
 *   <li>Como mucho {@value #MAX_CONEXIONES} conexiones.</li>
 * </ul>
 */
@Component
public class CanalPanel extends CanalSse {

    static final int MAX_CONEXIONES = 20;
    static final Duration DURACION = Duration.ofMinutes(30);

    public CanalPanel() {
        this(() -> new SseEmitter(DURACION.toMillis()));
    }

    CanalPanel(Supplier<SseEmitter> fabrica) {
        super(fabrica, MAX_CONEXIONES, MAX_CONEXIONES);
    }

    public SseEmitter suscribir() {
        return abrir(null);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void alCrearSolicitud(SolicitudCreadaEvent evento) {
        difundir("solicitud");
    }

    void difundir(String tipo) {
        difundir(tipo, tipo);
    }
}
