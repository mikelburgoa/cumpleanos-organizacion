package com.cumples.backend.comun;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Limita cuántas veces puede hacer algo una misma IP en una ventana de tiempo
 * (ventana deslizante en memoria). Suficiente para un solo servidor; con varios
 * habría que guardarlo en un sitio compartido (Redis, la base de datos…).
 */
@Component
public class LimitadorPeticiones {

    static final int MAXIMO = 5;
    static final Duration VENTANA = Duration.ofMinutes(15);

    private final Map<String, Deque<Instant>> registro = new ConcurrentHashMap<>();
    private final Clock reloj;

    public LimitadorPeticiones(Clock reloj) {
        this.reloj = reloj;
    }

    /** true si se permite; false si esa IP ha superado el límite. */
    public boolean permitir(String accion, String ip) {
        Instant ahora = Instant.now(reloj);
        Deque<Instant> marcas = registro.computeIfAbsent(accion + "|" + ip, k -> new ArrayDeque<>());
        synchronized (marcas) {
            while (!marcas.isEmpty() && marcas.peekFirst().isBefore(ahora.minus(VENTANA))) {
                marcas.pollFirst();
            }
            if (marcas.size() >= MAXIMO) return false;
            marcas.addLast(ahora);
            return true;
        }
    }

    /** Limpieza periódica para que el mapa no crezca sin fin. */
    @Scheduled(fixedRate = 15 * 60 * 1000)
    void limpiar() {
        Instant limite = Instant.now(reloj).minus(VENTANA);
        registro.entrySet().removeIf(e -> {
            synchronized (e.getValue()) {
                return e.getValue().isEmpty() || e.getValue().peekLast().isBefore(limite);
            }
        });
    }
}
