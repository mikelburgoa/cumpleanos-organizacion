package com.cumples.backend.admin;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import com.cumples.backend.email.EnvioEmail;

/** Textos para pedir la opinión a una familia, en su idioma (castellano o catalán). */
@Component
public class MensajesOpinion {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final EnvioEmail email;

    public MensajesOpinion(EnvioEmail email) {
        this.email = email;
    }

    /** Envía el email a la familia. Devuelve false si no se ha podido enviar. */
    public boolean enviarEmail(String para, String nombre, String firma, LocalDate fecha, String idioma, String enlace) {
        boolean ca = "ca".equals(idioma);
        String f = fecha.format(FECHA);
        String asunto = ca ? "Com va anar la festa?" : "¿Qué tal fue la fiesta?";
        String saludo = (ca ? "Hola " : "Hola ") + nombre + ",";
        String cuerpo = ca
                ? "Gràcies per confiar en Festes Illes per a la festa del " + f + "! Si et ve de gust, ens ajudaria molt que ens expliquessis com va anar. Només és un minut."
                : "¡Gracias por confiar en Festes Illes para la fiesta del " + f + "! Si te apetece, nos ayudaría mucho que nos contaras qué tal fue. Solo es un minuto.";
        String boton = ca ? "Deixar la meva opinió" : "Dejar mi opinión";
        String nota = ca
                ? "L'enllaç és personal, només serveix una vegada i caduca d'aquí a 30 dies."
                : "El enlace es personal, solo sirve una vez y caduca en 30 días.";
        String despedida = (ca ? "Una abraçada,\n" : "Un abrazo,\n") + firma + " · Festes Illes";

        String texto = saludo + "\n\n" + cuerpo + "\n\n" + enlace + "\n\n" + nota + "\n\n" + despedida + "\n";
        String html = """
                <div style="font-family:Arial,sans-serif;color:#0B2E4F;max-width:520px">
                  <p style="font-size:12px;letter-spacing:.15em;color:#1A7F86;margin:0 0 8px">FESTES ILLES</p>
                  <h1 style="font-size:24px;margin:0 0 14px">%s</h1>
                  <p style="font-size:14px;line-height:1.6;margin:0 0 20px">%s</p>
                  <a href="%s" style="display:inline-block;background:#F2C14E;color:#07213A;padding:12px 18px;text-decoration:none;font-weight:bold">%s</a>
                  <p style="font-size:12px;line-height:1.6;color:#2C4A66;margin:24px 0 0">%s</p>
                  <p style="font-size:14px;line-height:1.6;margin:16px 0 0;white-space:pre-line">%s</p>
                </div>
                """.formatted(e(saludo), e(cuerpo), e(enlace), e(boton), e(nota), e(despedida));
        return email.enviar(para, asunto, texto, html);
    }

    /** Enlace de WhatsApp con el mensaje ya escrito. Si el número tiene 9 cifras, se asume España. */
    public static String enlaceWhatsapp(String telefono, String nombre, String firma, String idioma, String enlace) {
        String texto = "ca".equals(idioma)
                ? "Hola " + nombre + ", sóc " + firma + " de Festes Illes. Gràcies per confiar en nosaltres per a la festa! "
                  + "Si et ve de gust, aquí pots deixar la teva opinió (només és un minut): " + enlace
                : "Hola " + nombre + ", soy " + firma + " de Festes Illes. ¡Gracias por confiar en nosotros para la fiesta! "
                  + "Si te apetece, aquí puedes dejar tu opinión (solo es un minuto): " + enlace;
        String cifras = telefono.replaceAll("\\D", "");
        if (cifras.length() == 9) cifras = "34" + cifras;
        return "https://wa.me/" + cifras + "?text=" + URLEncoder.encode(texto, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String e(String s) { return s == null ? "" : HtmlUtils.htmlEscape(s); }
}
