package com.cumples.backend.email;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Envía por la API HTTPS de Resend (no por SMTP: Render gratis bloquea los puertos SMTP).
 * Si no hay clave configurada, no envía nada y solo lo anota en el log.
 */
@Component
public class ResendEnvioEmail implements EnvioEmail {

    private static final Logger log = LoggerFactory.getLogger(ResendEnvioEmail.class);

    private final RestClient cliente;
    private final String clave;
    private final String remitente;
    private final String prefijo;

    public ResendEnvioEmail(@Value("${app.email.resend-api-key:}") String clave,
                            @Value("${app.email.remitente}") String remitente,
                            @Value("${app.entorno:}") String entorno) {
        this.clave = clave;
        this.remitente = remitente;
        // En preproducción el asunto lleva [PRE]: así nunca confundes un aviso de pruebas con uno real
        this.prefijo = entorno == null || entorno.isBlank() ? "" : "[" + entorno.strip().toUpperCase() + "] ";
        SimpleClientHttpRequestFactory tiempos = new SimpleClientHttpRequestFactory();
        tiempos.setConnectTimeout(Duration.ofSeconds(5));
        tiempos.setReadTimeout(Duration.ofSeconds(10));
        this.cliente = RestClient.builder()
                .baseUrl("https://api.resend.com")
                .requestFactory(tiempos)
                .build();
    }

    @Override
    public boolean enviar(String para, String asunto, String texto, String html) {
        if (clave.isBlank() || para == null || para.isBlank()) {
            log.info("Email desactivado (falta RESEND_API_KEY o destinatario). No se envía: \"{}\"", asunto);
            return false;
        }
        try {
            cliente.post()
                    .uri("/emails")
                    .header("Authorization", "Bearer " + clave)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "from", remitente,
                            "to", List.of(para),
                            "subject", prefijo + asunto,
                            "text", texto,
                            "html", html))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Email enviado: \"{}\"", asunto);
            return true;
        } catch (RestClientException e) {
            // Nunca registramos la clave ni el contenido, solo el motivo
            log.error("No se pudo enviar el email \"{}\": {}", asunto, e.getMessage());
            return false;
        }
    }
}
