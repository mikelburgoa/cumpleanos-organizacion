package com.cumples.backend.tiemporeal;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Base de los canales en directo (Server-Sent Events): guarda las conexiones abiertas en memoria
 * (vale con un único servidor), las limita (en total y por IP; si se pasa, se cierra la más antigua,
 * que reconecta sola), manda un latido cada 25 s para que el proxy de Render no las corte y
 * olvida sin más las que se han cerrado.
 */
abstract class CanalSse {

    private static final Logger log = LoggerFactory.getLogger(CanalSse.class);

    private record Conexion(SseEmitter emisor, String ip) { }

    private final List<Conexion> conexiones = new CopyOnWriteArrayList<>();
    private final Supplier<SseEmitter> fabrica;
    private final int maximo;
    private final int maximoPorIp;

    protected CanalSse(Supplier<SseEmitter> fabrica, int maximo, int maximoPorIp) {
        this.fabrica = fabrica;
        this.maximo = maximo;
        this.maximoPorIp = maximoPorIp;
    }

    protected SseEmitter abrir(String ip) {
        SseEmitter emisor = fabrica.get();
        Conexion nueva = new Conexion(emisor, ip);
        emisor.onCompletion(() -> conexiones.remove(nueva));
        emisor.onTimeout(() -> { conexiones.remove(nueva); emisor.complete(); });
        emisor.onError(e -> conexiones.remove(nueva));
        while (conexiones.stream().filter(c -> Objects.equals(c.ip(), ip)).count() >= maximoPorIp) {
            cerrar(conexiones.stream().filter(c -> Objects.equals(c.ip(), ip)).findFirst().orElseThrow());
        }
        while (conexiones.size() >= maximo) cerrar(conexiones.get(0));
        conexiones.add(nueva);
        enviar(nueva, SseEmitter.event().name("conectado").data("ok"));
        return emisor;
    }

    @Scheduled(fixedRate = 25_000)
    public void latido() {
        for (Conexion c : conexiones) enviar(c, SseEmitter.event().comment("latido"));
    }

    protected void difundir(String tipo, String datos) {
        for (Conexion c : conexiones) enviar(c, SseEmitter.event().name(tipo).data(datos));
    }

    int conexionesAbiertas() {
        return conexiones.size();
    }

    private void cerrar(Conexion c) {
        conexiones.remove(c);
        c.emisor().complete();
    }

    private void enviar(Conexion c, SseEmitter.SseEventBuilder evento) {
        try {
            c.emisor().send(evento);
        } catch (IOException | IllegalStateException e) {
            // La página se cerró o perdió la conexión: se olvida sin más (no es un error de la aplicación)
            conexiones.remove(c);
            log.debug("Conexión en directo cerrada: {}", e.getMessage());
        }
    }
}
