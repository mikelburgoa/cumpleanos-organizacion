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

    /** Un servicio que la familia puede elegir: precio fijo (piñata) o por niño (merienda). */
    public record Extra(@NotBlank @Size(max = 60) String nombreEs, @NotBlank @Size(max = 60) String nombreCa,
                        @Min(0) @Max(5000) int precio, boolean porNino) { }

    /** Precio base opcional por franja (vacío = no suma nada) y los servicios. */
    public record Precios(boolean publicados,
                          @Min(0) @Max(10000) Integer manana, @Min(0) @Max(10000) Integer tarde, @Min(0) @Max(10000) Integer diaCompleto,
                          @NotNull @Size(max = 20) List<@Valid Extra> extras) {
        static final Precios SIN_PUBLICAR = new Precios(false, null, null, null, List.of());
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
                extras.findAllByOrderByOrden().stream()
                        .map(e -> new Extra(e.getNombreEs(), e.getNombreCa(), e.getPrecio(), e.isPorNino())).toList());
    }

    /** Lo que ve la web: nada hasta que se publican. */
    @Transactional(readOnly = true)
    public Precios preciosPublicos() {
        Precios p = precios();
        return p.publicados() ? p : Precios.SIN_PUBLICAR;
    }

    @Transactional
    public Precios guardarPrecios(Precios p) {
        if (p.publicados() && p.manana() == null && p.tarde() == null && p.diaCompleto() == null && p.extras().isEmpty()) {
            throw new PeticionInvalidaException("precios_vacios"); // no se puede publicar sin ningún precio
        }
        tarifa().cambiar(p.publicados(), p.manana(), p.tarde(), p.diaCompleto(), Instant.now(reloj));
        extras.borrarTodos();
        IntStream.range(0, p.extras().size()).forEach(i -> {
            Extra e = p.extras().get(i);
            extras.save(new TarifaExtra(i, e.nombreEs().strip(), e.nombreCa().strip(), e.precio(), e.porNino()));
        });
        return precios();
    }

    private Tarifa tarifa() {
        return tarifas.findById((short) 1).orElseThrow(() -> new IllegalStateException("Falta la fila de tarifa (migración V9)"));
    }

    /** Lo que se guarda en la solicitud: niños, servicios reconocidos y precio (null si no hay precios publicados). */
    public record Estimacion(Integer ninos, String servicios, Integer precio) { }

    /**
     * Recalcula el presupuesto con las tarifas guardadas. Solo cuentan los servicios que existen
     * (por su nombre en castellano o en catalán); lo demás se ignora. Mismo cálculo que la web:
     * base de la franja + servicios fijos + servicios por niño × niños.
     */
    @Transactional(readOnly = true)
    public Estimacion estimar(com.cumples.backend.solicitud.Franja franja, Integer ninos, List<String> elegidos) {
        Integer n = ninos == null ? null : Math.max(1, Math.min(200, ninos));
        Precios p = precios();
        List<Extra> validos = elegidos == null ? List.of() : p.extras().stream()
                .filter(e -> elegidos.stream().anyMatch(x -> x != null
                        && (x.strip().equalsIgnoreCase(e.nombreEs()) || x.strip().equalsIgnoreCase(e.nombreCa()))))
                .toList();
        String nombres = validos.isEmpty() ? null : String.join(", ", validos.stream().map(Extra::nombreEs).toList());

        Integer precio = null;
        if (p.publicados() && franja != null) {
            Integer base = switch (franja) {
                case MANANA -> p.manana();
                case TARDE -> p.tarde();
                case DIA_COMPLETO -> p.diaCompleto();
            };
            boolean faltanNinos = n == null && validos.stream().anyMatch(Extra::porNino);
            if (!faltanNinos && (base != null || !validos.isEmpty())) {
                int total = base == null ? 0 : base;
                for (Extra e : validos) total += e.precio() * (e.porNino() ? n : 1);
                precio = total;
            }
        }
        return new Estimacion(n, nombres, precio);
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
