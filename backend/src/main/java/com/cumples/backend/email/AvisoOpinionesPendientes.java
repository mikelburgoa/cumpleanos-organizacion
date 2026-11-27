package com.cumples.backend.email;

import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.HtmlUtils;

import com.cumples.backend.admin.RecordatorioOpiniones;

/** Recuerda a la organizadora que ya puede pedir opinión a las fiestas recientes. */
@Component
public class AvisoOpinionesPendientes {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final EnvioEmail email;
    private final String destino;
    private final String urlPanel;

    public AvisoOpinionesPendientes(EnvioEmail email, @Value("${app.email.avisos-a:}") String destino,
                                    @Value("${app.email.url-panel}") String urlPanel) {
        this.email = email;
        this.destino = destino;
        this.urlPanel = urlPanel;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void avisar(RecordatorioOpiniones.OpinionesPendientes ev) {
        int n = ev.fiestas().size();
        String titulo = n == 1 ? "Ya puedes pedir opinión a 1 familia" : "Ya puedes pedir opinión a " + n + " familias";
        String lista = ev.fiestas().stream().map(f -> "· " + f.fecha().format(FECHA) + " — " + f.nombre())
                .collect(Collectors.joining("\n"));
        String filas = ev.fiestas().stream()
                .map(f -> "<li>" + e(f.fecha().format(FECHA)) + " — " + e(f.nombre()) + "</li>")
                .collect(Collectors.joining());
        String texto = titulo + "\n\n" + lista
                + "\n\nEn el panel, en Solicitudes → Realizadas, pulsa «Pedir opinión» en cada una.\n\n" + urlPanel + "\n";
        String html = """
                <div style="font-family:Arial,sans-serif;color:#0B2E4F;max-width:520px">
                  <p style="font-size:12px;letter-spacing:.15em;color:#1A7F86;margin:0 0 8px">OPINIONES</p>
                  <h1 style="font-size:24px;margin:0 0 14px">%s</h1>
                  <ul style="font-size:14px;line-height:1.8;padding-left:18px;margin:0 0 16px">%s</ul>
                  <p style="font-size:14px;line-height:1.6;margin:0 0 20px">En <strong>Solicitudes → Realizadas</strong>, pulsa «Pedir opinión» en cada una.</p>
                  <a href="%s" style="display:inline-block;background:#F2C14E;color:#07213A;padding:12px 18px;text-decoration:none;font-weight:bold">Abrir el panel</a>
                </div>
                """.formatted(e(titulo), filas, e(urlPanel));
        email.enviar(destino, titulo, texto, html);
    }

    private static String e(String s) { return s == null ? "" : HtmlUtils.htmlEscape(s); }
}
