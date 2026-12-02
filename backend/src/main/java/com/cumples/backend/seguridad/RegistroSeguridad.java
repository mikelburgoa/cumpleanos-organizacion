package com.cumples.backend.seguridad;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PreDestroy;

/**
 * Registro de eventos de seguridad, pensado para que no se pierdan:
 * <ul>
 *   <li>Cada evento sale en el log de Render (logger «SEGURIDAD», con IP e id de petición) y además
 *       se guarda en la base de datos 12 meses: aunque Render borre sus logs, aquí siguen.</li>
 *   <li>Se acumulan en memoria y se guardan una vez por minuto agrupados (tipo + IP + detalle → una fila
 *       con «veces»). Un ataque de miles de peticiones son pocas filas, y la petición nunca espera a la BD.</li>
 *   <li>Como mucho {@value #MAX_FILAS_POR_MINUTO} filas distintas por minuto; si llegan más, se cuentan
 *       y se guarda una fila EVENTOS_DESCARTADOS: un atacante no puede llenar la base de datos.</li>
 *   <li>Si guardar falla, la web sigue funcionando (queda un aviso en el log).</li>
 * </ul>
 */
@Service
public class RegistroSeguridad {

    static final int MAX_FILAS_POR_MINUTO = 300;
    static final Duration CONSERVACION = Duration.ofDays(365);
    private static final int MAX_DETALLE = 300;

    private static final Logger log = LoggerFactory.getLogger("SEGURIDAD");
    private static final Logger interno = LoggerFactory.getLogger(RegistroSeguridad.class);

    private final EventoSeguridadRepository repo;
    private final Alertas alertas;
    private final Clock reloj;

    /** Lectura = anotar (muchos a la vez); escritura = cambiar el lote al volcar (uno solo). */
    private final ReentrantReadWriteLock cerrojo = new ReentrantReadWriteLock();
    private ConcurrentHashMap<Clave, Agregado> pendientes = new ConcurrentHashMap<>();
    private final AtomicLong descartados = new AtomicLong();

    record Clave(TipoEvento tipo, String ip, String detalle) { }

    public RegistroSeguridad(EventoSeguridadRepository repo, Alertas alertas, Clock reloj) {
        this.repo = repo;
        this.alertas = alertas;
        this.reloj = reloj;
    }

    /** Anota el evento y lo escribe en el log. La IP sale del contexto de la petición actual. */
    public void evento(TipoEvento tipo, String detalle) {
        String limpio = limpiar(detalle);
        log.warn("{}{}", tipo, limpio == null ? "" : ": " + limpio);
        anotar(tipo, MDC.get(FiltroContextoLog.IP), limpio);
    }

    /** Solo lo guarda (sin escribir en el log): lo usa la captura de errores, que ya viene del log. */
    public void anotar(TipoEvento tipo, String ip, String detalle) {
        String limpio = limpiar(detalle);
        String ipLimpia = FiltroContextoLog.ipLimpia(ip);
        Instant ahora = Instant.now(reloj);
        Clave clave = new Clave(tipo, ipLimpia, tipo.porDetalle() ? limpio : null);
        cerrojo.readLock().lock();
        try {
            if (pendientes.size() >= MAX_FILAS_POR_MINUTO && !pendientes.containsKey(clave)) {
                descartados.incrementAndGet();
                return;
            }
            pendientes.compute(clave, (k, a) -> a == null ? Agregado.nuevo(tipo, ipLimpia, limpio, ahora) : a.sumar(limpio, ahora));
        } finally {
            cerrojo.readLock().unlock();
        }
    }

    /** Cada minuto (y al apagar el servidor) guarda lo acumulado y revisa si hay que avisar. */
    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT1M")
    @PreDestroy
    public void volcar() {
        Map<Clave, Agregado> lote;
        long perdidos;
        cerrojo.writeLock().lock();
        try {
            lote = pendientes;
            pendientes = new ConcurrentHashMap<>();
            perdidos = descartados.getAndSet(0);
        } finally {
            cerrojo.writeLock().unlock();
        }
        List<Agregado> agregados = new ArrayList<>(lote.values());
        if (perdidos > 0) {
            Instant ahora = Instant.now(reloj);
            agregados.add(new Agregado(TipoEvento.EVENTOS_DESCARTADOS, null,
                    perdidos + " eventos sin detalle por exceso en un minuto (posible ataque masivo)",
                    ahora, ahora, (int) Math.min(perdidos, Integer.MAX_VALUE)));
        }
        if (!agregados.isEmpty()) {
            try {
                repo.saveAll(agregados.stream().map(Agregado::aEntidad).toList());
            } catch (RuntimeException e) {
                // WARN y no ERROR: un ERROR se volvería a capturar como evento y daría vueltas
                interno.warn("No se pudieron guardar {} eventos de seguridad: {}", agregados.size(), e.getMessage());
            }
        }
        try {
            alertas.revisar(agregados);
        } catch (RuntimeException e) {
            interno.warn("No se pudieron revisar las alertas: {}", e.getMessage());
        }
    }

    @Scheduled(cron = "0 40 4 * * *", zone = "Europe/Madrid")
    @Transactional
    public void limpiar() {
        int n = repo.borrarAnterioresA(Instant.now(reloj).minus(CONSERVACION));
        if (n > 0) interno.info("Eventos de seguridad: {} filas de hace más de 12 meses borradas", n);
    }

    /** Para el panel: lo de los últimos días y los totales por tipo (24 h y periodo elegido). */
    @Transactional(readOnly = true)
    public Informe informe(int dias) {
        int d = Math.min(Math.max(dias, 1), 365);
        Instant ahora = Instant.now(reloj);
        Instant desde = ahora.minus(Duration.ofDays(d));
        List<EventoDto> eventos = repo.findByUltimaGreaterThanEqualOrderByUltimaDesc(desde, Limit.of(500))
                .stream().map(EventoDto::de).toList();
        return new Informe(d, contar(ahora.minus(Duration.ofHours(24))), contar(desde), eventos);
    }

    private Map<String, Long> contar(Instant desde) {
        Map<String, Long> totales = new LinkedHashMap<>();
        for (Object[] fila : repo.contarPorTipo(desde)) {
            totales.put(String.valueOf(fila[0]), ((Number) fila[1]).longValue());
        }
        return totales;
    }

    /** Sin saltos de línea (nadie puede inventar líneas de log) y como mucho 300 caracteres. */
    static String limpiar(String s) {
        if (s == null) return null;
        String limpio = s.replaceAll("[\\p{Cntrl}]", " ").strip();
        if (limpio.isEmpty()) return null;
        return limpio.length() > MAX_DETALLE ? limpio.substring(0, MAX_DETALLE) : limpio;
    }

    public record Informe(int dias, Map<String, Long> ultimas24h, Map<String, Long> periodo, List<EventoDto> eventos) { }

    public record EventoDto(Long id, String tipo, String ip, String detalle, Instant primera, Instant ultima, int veces) {
        static EventoDto de(EventoSeguridad e) {
            return new EventoDto(e.getId(), e.getTipo().name(), e.getIp(), e.getDetalle(), e.getPrimera(), e.getUltima(), e.getVeces());
        }
    }
}
