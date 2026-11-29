package com.cumples.backend.email;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.HtmlUtils;

import com.cumples.backend.solicitud.Franja;
import com.cumples.backend.solicitud.SolicitudCreadaEvent;

/**
 * Avisa a la organizadora de cada solicitud nueva.
 * - AFTER_COMMIT: solo si la solicitud se ha guardado de verdad.
 * - @Async: en segundo plano, la familia no espera al email y si falla no le afecta.
 */
@Component
public class AvisoNuevaSolicitud {

    private static final Locale ES = Locale.of("es", "ES");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", ES);

    private final EnvioEmail email;
    private final String destino;
    private final String urlPanel;

    public AvisoNuevaSolicitud(EnvioEmail email,
                               @Value("${app.email.avisos-a:}") String destino,
                               @Value("${app.email.url-panel}") String urlPanel) {
        this.email = email;
        this.destino = destino;
        this.urlPanel = urlPanel;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void alCrearSolicitud(SolicitudCreadaEvent s) {
        String fecha = capitalizar(s.fecha().format(FECHA));
        String franja = franja(s.franja());
        String contacto = s.telefono() != null ? "Teléfono: " + s.telefono() : "Email: " + s.email();
        String idioma = "ca".equals(s.idioma()) ? "catalán" : "castellano";
        String presupuesto = presupuesto(s);

        // El asunto no lleva datos que escriba la familia (ni saltos de línea ni texto libre)
        String asunto = "Nueva solicitud: " + fecha + " (" + franja + ")";

        String texto = """
                Nueva solicitud de fiesta

                Fecha: %s
                Franja: %s
                Nombre: %s
                %s
                Idioma: %s
                %s
                Mensaje:
                %s

                Gestiónala en el panel: %s
                """.formatted(fecha, franja, s.nombre(), contacto, idioma,
                        presupuesto.isEmpty() ? "" : "Presupuesto: " + presupuesto + "\n", s.mensaje(), urlPanel);

        // En el HTML todo lo que escribió la familia va escapado: no puede colar etiquetas ni enlaces
        String html = """
                <div style="font-family:Arial,sans-serif;color:#0B2E4F;max-width:560px">
                  <p style="font-size:12px;letter-spacing:.15em;color:#1A7F86;margin:0 0 8px">NUEVA SOLICITUD</p>
                  <h1 style="font-size:24px;margin:0 0 16px">%s</h1>
                  <table style="font-size:14px;line-height:1.6;border-collapse:collapse">
                    <tr><td style="padding:2px 16px 2px 0;color:#2C4A66">Franja</td><td>%s</td></tr>
                    <tr><td style="padding:2px 16px 2px 0;color:#2C4A66">Nombre</td><td>%s</td></tr>
                    <tr><td style="padding:2px 16px 2px 0;color:#2C4A66">Contacto</td><td>%s</td></tr>
                    <tr><td style="padding:2px 16px 2px 0;color:#2C4A66">Idioma</td><td>%s</td></tr>
                    %s
                  </table>
                  <p style="font-size:14px;line-height:1.6;white-space:pre-line;background:#F3F8F9;padding:12px 14px;margin:16px 0">%s</p>
                  <a href="%s" style="display:inline-block;background:#F2C14E;color:#07213A;padding:12px 18px;text-decoration:none;font-weight:bold">Abrir el panel</a>
                </div>
                """.formatted(e(fecha), e(franja), e(s.nombre()), e(contacto), e(idioma),
                        presupuesto.isEmpty() ? "" : "<tr><td style=\"padding:2px 16px 2px 0;color:#2C4A66\">Presupuesto</td><td>" + e(presupuesto) + "</td></tr>",
                        e(s.mensaje()), e(urlPanel));

        email.enviar(destino, asunto, texto, html);
    }

    /** "15 niños · Merienda, Piñata · aprox. 85 €" (vacío si no marcó nada). */
    static String presupuesto(SolicitudCreadaEvent s) {
        java.util.List<String> partes = new java.util.ArrayList<>();
        if (s.ninos() != null) partes.add(s.ninos() + (s.ninos() == 1 ? " niño" : " niños"));
        if (s.servicios() != null) partes.add(s.servicios());
        if (s.precioAproximado() != null) partes.add("aprox. " + s.precioAproximado() + " €");
        return String.join(" · ", partes);
    }

    private static String e(String s) {
        return s == null ? "" : HtmlUtils.htmlEscape(s);
    }

    private static String capitalizar(String s) {
        return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(ES) + s.substring(1);
    }

    private static String franja(Franja f) {
        return switch (f) {
            case MANANA -> "mañana";
            case TARDE -> "tarde";
            case DIA_COMPLETO -> "día completo";
        };
    }
}
