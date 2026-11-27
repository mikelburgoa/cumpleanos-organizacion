package com.cumples.backend.admin;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping; 
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.cumples.backend.solicitud.EstadoSolicitud;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Todo lo que cuelga de /api/admin exige un JWT válido (ver SecurityConfig). */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final GestionSolicitudesService solicitudes;
    private final GestionDiasService dias;

    private final com.cumples.backend.calendario.FestivosService festivos;
    private final com.cumples.backend.auditoria.RegistroActividad registro;

    public AdminController(GestionSolicitudesService solicitudes, GestionDiasService dias,
                           com.cumples.backend.calendario.FestivosService festivos,
                           com.cumples.backend.auditoria.RegistroActividad registro) {
        this.festivos = festivos;
        this.registro = registro;
        this.solicitudes = solicitudes;
        this.dias = dias;
    }

    /** Quién soy: el frontend lo usa para saludar y para comprobar que el token sigue valiendo. */
    @GetMapping("/yo")
    public Map<String, Object> yo(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("nombre", jwt.getClaimAsString("nombre"), "email", jwt.getClaimAsString("email"),
                "expiraEn", jwt.getExpiresAt());
    }

    // ---------- Solicitudes ----------

    @GetMapping("/solicitudes")
    public List<GestionSolicitudesService.SolicitudDto> listar(@RequestParam(required = false) EstadoSolicitud estado) {
        return solicitudes.listar(estado);
    }

    @GetMapping("/solicitudes/resumen")
    public Map<EstadoSolicitud, Long> resumen() {
        return solicitudes.contar();
    }

    @PatchMapping("/solicitudes/{id}/estado")
    public GestionSolicitudesService.SolicitudDto cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambioEstado cambio,
                                                               @AuthenticationPrincipal Jwt jwt) {
        var r = solicitudes.cambiarEstado(id, cambio.estado(), jwt.getSubject());
        registro.registrar(jwt, "SOLICITUD_ESTADO", "Solicitud #" + id + " → " + cambio.estado());
        return r;
    }

    @PutMapping("/solicitudes/{id}/notas")
    public GestionSolicitudesService.SolicitudDto cambiarNotas(@PathVariable Long id, @Valid @RequestBody Notas n,
                                                               @AuthenticationPrincipal Jwt jwt) {
        var r = solicitudes.cambiarNotas(id, n.notas(), jwt.getSubject());
        registro.registrar(jwt, "SOLICITUD_NOTAS", "Solicitud #" + id);
        return r;
    }

    @DeleteMapping("/solicitudes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        solicitudes.eliminar(id, jwt.getSubject());
        registro.registrar(jwt, "SOLICITUD_ELIMINADA", "Solicitud #" + id);
    }

    // ---------- Días bloqueados ----------

    @GetMapping("/dias-bloqueados")
    public List<GestionDiasService.DiaDto> listarDias(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return dias.listar(desde, hasta);
    }

    /** Festivos oficiales del año (nacionales y de Baleares) para marcarlos en el calendario. */
    @GetMapping("/festivos")
    public List<com.cumples.backend.calendario.FestivosService.Festivo> festivos(@RequestParam int anio) {
        return festivos.de(anio);
    }

    @PostMapping("/dias-bloqueados")
    @ResponseStatus(HttpStatus.CREATED)
    public GestionDiasService.DiaDto bloquear(@Valid @RequestBody NuevoBloqueo b, @AuthenticationPrincipal Jwt jwt) {
        var r = dias.bloquear(b.fecha(), b.motivo(), jwt.getSubject());
        registro.registrar(jwt, "DIA_BLOQUEADO", b.fecha().toString());
        return r;
    }

    @DeleteMapping("/dias-bloqueados/{fecha}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desbloquear(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                            @AuthenticationPrincipal Jwt jwt) {
        dias.desbloquear(fecha, jwt.getSubject());
        registro.registrar(jwt, "DIA_LIBERADO", fecha.toString());
    }

    public record CambioEstado(@NotNull EstadoSolicitud estado) { }

    public record Notas(@Size(max = 2000) String notas) { }

    public record NuevoBloqueo(@NotNull LocalDate fecha, @Size(max = 200) String motivo) { }
}
