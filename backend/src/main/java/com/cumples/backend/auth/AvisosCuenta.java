package com.cumples.backend.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.HtmlUtils;

import com.cumples.backend.email.EnvioEmail;

/** Emails de la cuenta de administración. Se envían tras guardar y en segundo plano. */
@Component
public class AvisosCuenta {

    private final EnvioEmail email;
    private final String urlPanel;

    public AvisosCuenta(EnvioEmail email, @Value("${app.email.url-panel}") String urlPanel) {
        this.email = email;
        this.urlPanel = urlPanel;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void enlace(RecuperacionService.EnlaceSolicitado ev) {
        String texto = """
                Hola %s,

                Alguien (seguramente tú) ha pedido cambiar la contraseña del panel de Festes Illes.
                Para elegir una nueva, abre este enlace. Caduca en 30 minutos y solo sirve una vez:

                %s

                Si no lo has pedido tú, ignora este email: tu contraseña sigue igual.
                """.formatted(ev.nombre(), ev.enlace());
        String html = plantilla("CAMBIO DE CONTRASEÑA", "Elige una contraseña nueva",
                "Alguien (seguramente tú) ha pedido cambiar la contraseña del panel. El enlace caduca en 30 minutos y solo sirve una vez.",
                ev.enlace(), "Cambiar la contraseña",
                "Si no lo has pedido tú, ignora este email: tu contraseña sigue igual.");
        email.enviar(ev.email(), "Cambia la contraseña de tu panel", texto, html);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void cambiada(RecuperacionService.PasswordRestablecida ev) {
        String texto = """
                Hola %s,

                La contraseña del panel de Festes Illes se acaba de cambiar y se han cerrado todas las sesiones abiertas.

                Si has sido tú, no tienes que hacer nada. Si NO has sido tú, pide otro cambio de contraseña ya
                y revisa quién tiene acceso a tu correo.

                Panel: %s
                """.formatted(ev.nombre(), urlPanel);
        String html = plantilla("AVISO DE SEGURIDAD", "Tu contraseña se ha cambiado",
                "Se han cerrado todas las sesiones abiertas del panel. Si has sido tú, no tienes que hacer nada.",
                urlPanel, "Ir al panel",
                "Si NO has sido tú, pide otro cambio de contraseña cuanto antes y revisa quién tiene acceso a tu correo.");
        email.enviar(ev.email(), "Tu contraseña se ha cambiado", texto, html);
    }

    private static String plantilla(String antetitulo, String titulo, String texto, String url, String boton, String nota) {
        return """
                <div style="font-family:Arial,sans-serif;color:#0B2E4F;max-width:520px">
                  <p style="font-size:12px;letter-spacing:.15em;color:#1A7F86;margin:0 0 8px">%s</p>
                  <h1 style="font-size:24px;margin:0 0 14px">%s</h1>
                  <p style="font-size:14px;line-height:1.6;margin:0 0 20px">%s</p>
                  <a href="%s" style="display:inline-block;background:#F2C14E;color:#07213A;padding:12px 18px;text-decoration:none;font-weight:bold">%s</a>
                  <p style="font-size:12px;line-height:1.6;color:#2C4A66;margin:24px 0 0">%s</p>
                </div>
                """.formatted(e(antetitulo), e(titulo), e(texto), e(url), e(boton), e(nota));
    }

    private static String e(String s) { return s == null ? "" : HtmlUtils.htmlEscape(s); }
}
