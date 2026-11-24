package com.cumples.backend.foto;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.cumples.backend.comun.ServicioNoDisponibleException;

/**
 * Cloudinary por su API REST, con peticiones firmadas (SHA-1 de los parámetros + secreto).
 * El secreto nunca sale del servidor: el navegador sube la foto a NUESTRO backend, que valida
 * el archivo y lo reenvía a Cloudinary.
 */
@Component
public class CloudinaryAlmacen implements AlmacenFotos {

    private static final Logger log = LoggerFactory.getLogger(CloudinaryAlmacen.class);

    private final String nube;
    private final String clave;
    private final String secreto;
    private final String carpeta;
    private final Clock reloj;
    private final RestClient cliente;

    public CloudinaryAlmacen(@Value("${app.cloudinary.cloud-name:}") String nube,
                             @Value("${app.cloudinary.api-key:}") String clave,
                             @Value("${app.cloudinary.api-secret:}") String secreto,
                             @Value("${app.cloudinary.carpeta:festes}") String carpeta,
                             Clock reloj) {
        this.nube = nube;
        this.clave = clave;
        this.secreto = secreto;
        this.carpeta = carpeta;
        this.reloj = reloj;
        SimpleClientHttpRequestFactory tiempos = new SimpleClientHttpRequestFactory();
        tiempos.setConnectTimeout(Duration.ofSeconds(10));
        tiempos.setReadTimeout(Duration.ofSeconds(60));
        this.cliente = RestClient.builder().baseUrl("https://api.cloudinary.com/v1_1/").requestFactory(tiempos).build();
    }

    @Override
    public boolean configurado() {
        return !nube.isBlank() && !clave.isBlank() && !secreto.isBlank();
    }

    @Override
    @SuppressWarnings("unchecked")
    public FotoSubida subir(byte[] contenido, String nombreArchivo) {
        comprobarConfiguracion();
        Map<String, String> firmados = new TreeMap<>();
        firmados.put("folder", carpeta);
        firmados.put("timestamp", ahora());

        MultiValueMap<String, Object> cuerpo = new LinkedMultiValueMap<>();
        firmados.forEach(cuerpo::add);
        cuerpo.add("api_key", clave);
        cuerpo.add("signature", firmar(firmados));
        cuerpo.add("file", new ByteArrayResource(contenido) {
            @Override public String getFilename() { return nombreArchivo; }
        });

        try {
            Map<String, Object> r = cliente.post().uri(nube + "/image/upload")
                    .contentType(MediaType.MULTIPART_FORM_DATA).body(cuerpo)
                    .retrieve().body(Map.class);
            return new FotoSubida((String) r.get("public_id"), ((Number) r.get("width")).intValue(),
                    ((Number) r.get("height")).intValue());
        } catch (HttpStatusCodeException e) {
            log.error("Cloudinary rechazó la subida ({}): {}", e.getStatusCode(), motivo(e));
            throw new ServicioNoDisponibleException("error_almacen_fotos");
        } catch (RestClientException | NullPointerException | ClassCastException e) {
            log.error("Fallo al subir a Cloudinary: {}", e.getMessage());
            throw new ServicioNoDisponibleException("error_almacen_fotos");
        }
    }

    @Override
    public void borrar(String idPublico) {
        comprobarConfiguracion();
        Map<String, String> firmados = new TreeMap<>();
        firmados.put("public_id", idPublico);
        firmados.put("timestamp", ahora());

        MultiValueMap<String, Object> cuerpo = new LinkedMultiValueMap<>();
        firmados.forEach(cuerpo::add);
        cuerpo.add("api_key", clave);
        cuerpo.add("signature", firmar(firmados));
        try {
            cliente.post().uri(nube + "/image/destroy").contentType(MediaType.MULTIPART_FORM_DATA).body(cuerpo)
                    .retrieve().toBodilessEntity();
        } catch (HttpStatusCodeException e) {
            log.error("Cloudinary rechazó el borrado de {} ({}): {}", idPublico, e.getStatusCode(), motivo(e));
        } catch (RestClientException e) {
            // Si falla, la quitamos igualmente de la web; el archivo huérfano se puede limpiar desde Cloudinary
            log.error("No se pudo borrar {} de Cloudinary: {}", idPublico, e.getMessage());
        }
    }

    @Override
    public String url(String idPublico, int ancho) {
        // f_auto: el mejor formato para cada navegador (AVIF/WebP); q_auto: compresión automática.
        // Al transformar, Cloudinary no incluye los metadatos del original (EXIF, GPS…).
        return "https://res.cloudinary.com/" + nube + "/image/upload/f_auto,q_auto,c_limit,w_" + ancho + "/" + idPublico;
    }

    @Override
    public String urlRecortada(String idPublico, int ancho, int alto) {
        // c_fill rellena el hueco exacto; g_auto elige el encuadre detectando caras y sujetos.
        return "https://res.cloudinary.com/" + nube + "/image/upload/f_auto,q_auto,c_fill,g_auto,w_" + ancho
                + ",h_" + alto + "/" + idPublico;
    }

    /** Firma de Cloudinary: parámetros ordenados "a=1&b=2" + secreto, en SHA-1 hexadecimal. */
    String firmar(Map<String, String> ordenados) {
        StringBuilder sb = new StringBuilder();
        ordenados.forEach((k, v) -> { if (!sb.isEmpty()) sb.append('&'); sb.append(k).append('=').append(v); });
        sb.append(secreto);
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(sb.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Cloudinary explica los errores en la cabecera X-Cld-Error (a veces el cuerpo va vacío). */
    private static String motivo(HttpStatusCodeException e) {
        String cabecera = e.getResponseHeaders() == null ? null : e.getResponseHeaders().getFirst("X-Cld-Error");
        String cuerpo = e.getResponseBodyAsString();
        return cabecera != null ? cabecera : (cuerpo.isBlank() ? "(sin detalle)" : cuerpo);
    }

    private String ahora() {
        return String.valueOf(reloj.instant().getEpochSecond());
    }

    private void comprobarConfiguracion() {
        if (!configurado()) throw new ServicioNoDisponibleException("fotos_no_configuradas");
    }
}
