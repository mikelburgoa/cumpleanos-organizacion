package com.cumples.backend.calendario;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.cumples.backend.comun.PeticionInvalidaException;
import com.cumples.backend.comun.ServicioNoDisponibleException;

/**
 * Festivos oficiales de un año: los nacionales y los de la comunidad (Baleares por defecto),
 * desde la API pública y gratuita Nager.Date (sin clave). Se guardan en memoria por año:
 * solo se consulta una vez por año y arranque del servidor.
 * <p>
 * Los festivos locales de cada municipio no están en ninguna API: se bloquean a mano.
 */
@Service
public class FestivosService {

    public record Festivo(LocalDate fecha, String nombre) { }

    /** Lo que devuelve Nager.Date (solo los campos que usamos; el resto se ignora). */
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    record DiaNager(LocalDate date, String localName, boolean global, List<String> counties) { }

    private static final Logger log = LoggerFactory.getLogger(FestivosService.class);

    private final RestClient cliente;
    private final String region;
    private final Map<Integer, List<Festivo>> cache = new ConcurrentHashMap<>();

    public FestivosService(@Value("${app.festivos.region:ES-IB}") String region) {
        this.region = region;
        SimpleClientHttpRequestFactory tiempos = new SimpleClientHttpRequestFactory();
        tiempos.setConnectTimeout(Duration.ofSeconds(4));
        tiempos.setReadTimeout(Duration.ofSeconds(6));
        this.cliente = RestClient.builder().baseUrl("https://date.nager.at").requestFactory(tiempos).build();
    }

    public List<Festivo> de(int anio) {
        if (anio < 2020 || anio > 2100) throw new PeticionInvalidaException("anio_invalido");
        List<Festivo> guardados = cache.get(anio);
        if (guardados != null) return guardados;
        try {
            DiaNager[] dias = cliente.get().uri("/api/v3/PublicHolidays/{anio}/ES", anio).retrieve().body(DiaNager[].class);
            List<Festivo> festivos = filtrar(dias, region);
            cache.put(anio, festivos);
            return festivos;
        } catch (RestClientException | IllegalArgumentException | IllegalStateException e) {
            log.warn("No se pudieron consultar los festivos de {}: {}", anio, e.getMessage());
            throw new ServicioNoDisponibleException("festivos_no_disponibles");
        }
    }

    /** Se quedan los nacionales y los de la región; uno por fecha, en orden. */
    static List<Festivo> filtrar(DiaNager[] dias, String region) {
        Map<LocalDate, Festivo> porFecha = new LinkedHashMap<>();
        if (dias == null) return List.of();
        for (DiaNager d : dias) {
            boolean aplica = d.global() || (d.counties() != null && d.counties().contains(region));
            if (aplica && d.date() != null) porFecha.putIfAbsent(d.date(), new Festivo(d.date(), d.localName()));
        }
        List<Festivo> lista = new ArrayList<>(porFecha.values());
        lista.sort(Comparator.comparing(Festivo::fecha));
        return List.copyOf(lista);
    }
}
