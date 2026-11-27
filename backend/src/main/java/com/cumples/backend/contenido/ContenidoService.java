package com.cumples.backend.contenido;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cumples.backend.comun.PeticionInvalidaException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Contenido de la web que se edita desde el panel: precios orientativos y preguntas frecuentes.
 * Guardar sustituye la lista entera (así el orden es el que se ve en el panel).
 */
@Service
public class ContenidoService {

    public record Extra(@NotBlank @Size(max = 60) String nombreEs, @NotBlank @Size(max = 60) String nombreCa,
                        @Min(0) @Max(5000) int precio) { }

    /** Precio base por franja (vacío = esa franja no tiene precio), por niño a partir de los incluidos, y extras. */
    public record Precios(boolean publicados,
                          @Min(0) @Max(10000) Integer manana, @Min(0) @Max(10000) Integer tarde, @Min(0) @Max(10000) Integer diaCompleto,
                          @Min(0) @Max(500) int porNino, @Min(0) @Max(200) int ninosIncluidos,
                          @NotNull @Size(max = 15) List<@Valid Extra> extras) {
        static final Precios SIN_PUBLICAR = new Precios(false, null, null, null, 0, 0, List.of());
    }

    public record Pregunta(@NotBlank @Size(max = 200) String preguntaEs, @NotBlank @Size(max = 1500) String respuestaEs,
                           @NotBlank @Size(max = 200) String preguntaCa, @NotBlank @Size(max = 1500) String respuestaCa) { }

    public record Preguntas(@NotNull @Size(max = 30) List<@Valid Pregunta> preguntas) { }

    private final TarifaRepository tarifas;
    private final TarifaExtraRepository extras;
    private final PreguntaFrecuenteRepository preguntas;
    private final Clock reloj;

    public ContenidoService(TarifaRepository tarifas, TarifaExtraRepository extras, PreguntaFrecuenteRepository preguntas, Clock reloj) {
        this.tarifas = tarifas;
        this.extras = extras;
        this.preguntas = preguntas;
        this.reloj = reloj;
    }

    // ---------- Precios ----------

    @Transactional(readOnly = true)
    public Precios precios() {
        Tarifa t = tarifa();
        return new Precios(t.isPublicada(), t.getPrecioManana(), t.getPrecioTarde(), t.getPrecioDiaCompleto(),
                t.getPrecioPorNino(), t.getNinosIncluidos(),
                extras.findAllByOrderByOrden().stream().map(e -> new Extra(e.getNombreEs(), e.getNombreCa(), e.getPrecio())).toList());
    }

    /** Lo que ve la web: nada hasta que se publican. */
    @Transactional(readOnly = true)
    public Precios preciosPublicos() {
        Precios p = precios();
        return p.publicados() ? p : Precios.SIN_PUBLICAR;
    }

    @Transactional
    public Precios guardarPrecios(Precios p) {
        if (p.publicados() && p.manana() == null && p.tarde() == null && p.diaCompleto() == null) {
            throw new PeticionInvalidaException("precios_sin_base"); // no se puede publicar sin ningún precio
        }
        tarifa().cambiar(p.publicados(), p.manana(), p.tarde(), p.diaCompleto(), p.porNino(), p.ninosIncluidos(), Instant.now(reloj));
        extras.borrarTodos();
        IntStream.range(0, p.extras().size()).forEach(i -> {
            Extra e = p.extras().get(i);
            extras.save(new TarifaExtra(i, e.nombreEs().strip(), e.nombreCa().strip(), e.precio()));
        });
        return precios();
    }

    private Tarifa tarifa() {
        return tarifas.findById((short) 1).orElseThrow(() -> new IllegalStateException("Falta la fila de tarifa (migración V9)"));
    }

    // ---------- Preguntas frecuentes ----------

    @Transactional(readOnly = true)
    public List<Pregunta> preguntas() {
        return preguntas.findAllByOrderByOrden().stream()
                .map(q -> new Pregunta(q.getPreguntaEs(), q.getRespuestaEs(), q.getPreguntaCa(), q.getRespuestaCa())).toList();
    }

    @Transactional
    public List<Pregunta> guardarPreguntas(List<Pregunta> nuevas) {
        preguntas.borrarTodas();
        IntStream.range(0, nuevas.size()).forEach(i -> {
            Pregunta q = nuevas.get(i);
            preguntas.save(new PreguntaFrecuente(i, q.preguntaEs().strip(), q.respuestaEs().strip(), q.preguntaCa().strip(), q.respuestaCa().strip()));
        });
        return preguntas();
    }
}
