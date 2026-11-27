package com.cumples.backend.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Comprueba si una contraseña aparece en filtraciones conocidas, con la API gratuita
 * "Pwned Passwords" de Have I Been Pwned (más de 900 millones de contraseñas filtradas).
 * <p>
 * Privacidad (k-anonimato): la contraseña nunca sale del servidor. Se calcula su SHA-1 y solo se
 * envían los 5 primeros caracteres del hash. HIBP devuelve todos los hashes que empiezan igual
 * (cientos) y la comparación del resto se hace aquí. Con "Add-Padding" la respuesta lleva además
 * entradas de relleno, para que ni siquiera su tamaño dé pistas.
 * <p>
 * Si HIBP no responde, NO se bloquea el cambio (se registra en el log): es una capa extra, no
 * debe impedir cambiar la contraseña.
 */
@Component
public class ContrasenasFiltradas {

    private static final Logger log = LoggerFactory.getLogger(ContrasenasFiltradas.class);

    private final RestClient cliente;
    private final boolean activo;

    public ContrasenasFiltradas(@Value("${app.seguridad.comprobar-filtradas:true}") boolean activo) {
        this.activo = activo;
        SimpleClientHttpRequestFactory tiempos = new SimpleClientHttpRequestFactory();
        tiempos.setConnectTimeout(Duration.ofSeconds(3));
        tiempos.setReadTimeout(Duration.ofSeconds(4));
        this.cliente = RestClient.builder().baseUrl("https://api.pwnedpasswords.com").requestFactory(tiempos).build();
    }

    public boolean filtrada(String password) {
        if (!activo || password == null) return false;
        String hash = sha1(password);
        String prefijo = hash.substring(0, 5);
        try {
            String respuesta = cliente.get().uri("/range/{prefijo}", prefijo)
                    .header("Add-Padding", "true")
                    .header("User-Agent", "festes-illes")
                    .retrieve().body(String.class);
            return apareceEn(respuesta, hash.substring(5));
        } catch (RestClientException e) {
            log.warn("No se pudo consultar Pwned Passwords; se acepta la contraseña sin esta comprobación: {}", e.getMessage());
            return false;
        }
    }

    /** Cada línea es "SUFIJO:VECES". Las de relleno tienen 0 veces y no cuentan. */
    static boolean apareceEn(String respuesta, String sufijo) {
        if (respuesta == null) return false;
        for (String linea : respuesta.split("\\R")) {
            int dosPuntos = linea.indexOf(':');
            if (dosPuntos == 35 && linea.regionMatches(true, 0, sufijo, 0, 35)) {
                try {
                    return Long.parseLong(linea.substring(36).strip()) > 0;
                } catch (NumberFormatException e) {
                    return false;
                }
            }
        }
        return false;
    }

    static String sha1(String texto) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-1").digest(texto.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().withUpperCase().formatHex(h);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
