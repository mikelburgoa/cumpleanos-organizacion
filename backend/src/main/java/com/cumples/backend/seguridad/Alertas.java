package com.cumples.backend.seguridad;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import com.cumples.backend.email.EnvioEmail;

/**
 * Avisos por email para no tener que estar mirando los logs:
 * <ul>
 *   <li><b>Errores</b>: si la aplicación registra errores, un email con los primeros
 *       (como mucho uno cada {@code PAUSA_ERRORES}; los que lleguen entre medias van en el siguiente).</li>
 *   <li><b>Posible ataque</b>: {@value #UMBRAL_ATAQUE} o más eventos sospechosos en
 *       {@code VENTANA}, con las IP que más aparecen (como mucho uno por hora).</li>
 * </ul>
 * Se llama una vez por minuto desde {@link RegistroSeguridad#volcar()}.
 */
@Component
public class Alertas {

    static final Duration VENTANA = Duration.ofMinutes(10);
    static final int UMBRAL_ATAQUE = 30;
    static final Duration PAUSA_ERRORES = Duration.ofMinutes(15);
    static final Duration PAUSA_ATAQUES = Duration.ofHours(1);
    static final int MAX_MUESTRAS = 10;
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.of("Europe/Madrid"));

    private final EnvioEmail email;
    private final String destino;
    private final String urlPanel;
    private final Clock reloj;

    private record Minuto(Instant momento, List<Agregado> ataques) { }

    private final Deque<Minuto> ventana = new ArrayDeque<>();
    private final List<String> muestrasErrores = new ArrayList<>();
    private long erroresPendientes;
    private Instant primerError;
    private Instant ultimoAvisoErrores;
    private Instant ultimoAvisoAtaque;

    public Alertas(EnvioEmail email, @Value("${app.email.avisos-a:}") String destino,
                   @Value("${app.email.url-panel}") String urlPanel, Clock reloj) {
        this.email = email;
        this.destino = destino;
        this.urlPanel = urlPanel;
        this.reloj = reloj;
    }

    public synchronized void revisar(List<Agregado> minuto) {
        Instant ahora = Instant.now(reloj);
        revisarErrores(minuto, ahora);
        revisarAtaques(minuto, ahora);
    }

    private void revisarErrores(List<Agregado> minuto, Instant ahora) {
        for (Agregado a : minuto) {
            if (a.tipo() != TipoEvento.ERROR_APLICACION) continue;
            if (erroresPendientes == 0) primerError = a.primera();
            erroresPendientes += a.veces();
            if (muestrasErrores.size() < MAX_MUESTRAS) {
                muestrasErrores.add(HORA.format(a.ultima()) + " · " + a.detalle() + (a.veces() > 1 ? " (×" + a.veces() + ")" : ""));
            }
        }
        if (erroresPendientes == 0 || !pasado(ultimoAvisoErrores, PAUSA_ERRORES, ahora)) return;

        String titulo = erroresPendientes == 1 ? "1 error en la web" : erroresPendientes + " errores en la web";
        String intro = "Desde las " + HORA.format(primerError) + ". "
                + (erroresPendientes > muestrasErrores.size() ? "Los primeros:" : "Detalle:");
        enviar("ERRORES", titulo, intro, muestrasErrores,
                "Todos están en el panel, en Seguridad (tipo «Error de la aplicación»), y en los logs de Render.");
        ultimoAvisoErrores = ahora;
        erroresPendientes = 0;
        muestrasErrores.clear();
    }

    private void revisarAtaques(List<Agregado> minuto, Instant ahora) {
        ventana.addLast(new Minuto(ahora, minuto.stream().filter(a -> a.tipo().ataque()).toList()));
        while (!ventana.isEmpty() && ventana.peekFirst().momento().isBefore(ahora.minus(VENTANA))) ventana.removeFirst();

        List<Agregado> enVentana = ventana.stream().flatMap(m -> m.ataques().stream()).toList();
        long total = enVentana.stream().mapToLong(Agregado::veces).sum();
        if (total < UMBRAL_ATAQUE || !pasado(ultimoAvisoAtaque, PAUSA_ATAQUES, ahora)) return;

        Map<String, Long> porIp = new HashMap<>();
        Map<TipoEvento, Long> porTipo = new HashMap<>();
        for (Agregado a : enVentana) {
            porIp.merge(a.ip() == null ? "(sin IP)" : a.ip(), (long) a.veces(), Long::sum);
            porTipo.merge(a.tipo(), (long) a.veces(), Long::sum);
        }
        List<String> lineas = new ArrayList<>();
        porTipo.entrySet().stream().sorted(Map.Entry.<TipoEvento, Long>comparingByValue(Comparator.reverseOrder()))
                .forEach(e -> lineas.add(e.getKey() + ": " + e.getValue()));
        lineas.add("IP que más aparecen: " + porIp.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())).limit(5)
                .map(e -> e.getKey() + " (" + e.getValue() + ")").collect(Collectors.joining(", ")));

        enviar("SEGURIDAD", "Posible ataque: " + total + " eventos sospechosos en " + VENTANA.toMinutes() + " minutos",
                "La web ha frenado estos intentos (no hace falta hacer nada para que siga funcionando):", lineas,
                "Si ves logins fallidos o tokens falsos que no son tuyos, cambia la contraseña desde Mi cuenta.");
        ultimoAvisoAtaque = ahora;
    }

    private static boolean pasado(Instant ultimo, Duration pausa, Instant ahora) {
        return ultimo == null || !ahora.isBefore(ultimo.plus(pausa));
    }

    private void enviar(String etiqueta, String titulo, String intro, List<String> lineas, String pie) {
        String texto = titulo + "\n\n" + intro + "\n" + lineas.stream().map(l -> "· " + l).collect(Collectors.joining("\n"))
                + "\n\n" + pie + "\n\n" + urlPanel + "/seguridad\n";
        String html = """
                <div style="font-family:Arial,sans-serif;color:#0B2E4F;max-width:560px">
                  <p style="font-size:12px;letter-spacing:.15em;color:#84251a;margin:0 0 8px">%s</p>
                  <h1 style="font-size:22px;margin:0 0 14px">%s</h1>
                  <p style="font-size:14px;margin:0 0 8px">%s</p>
                  <ul style="font-size:13px;line-height:1.7;padding-left:18px;margin:0 0 16px;font-family:Consolas,monospace">%s</ul>
                  <p style="font-size:14px;line-height:1.6;margin:0 0 20px">%s</p>
                  <a href="%s/seguridad" style="display:inline-block;background:#F2C14E;color:#07213A;padding:12px 18px;text-decoration:none;font-weight:bold">Ver en el panel</a>
                </div>
                """.formatted(e(etiqueta), e(titulo), e(intro),
                        lineas.stream().map(l -> "<li>" + e(l) + "</li>").collect(Collectors.joining()), e(pie), e(urlPanel));
        email.enviar(destino, titulo, texto, html);
    }

    private static String e(String s) { return s == null ? "" : HtmlUtils.htmlEscape(s); }
}
