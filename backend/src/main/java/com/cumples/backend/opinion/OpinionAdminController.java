package com.cumples.backend.opinion;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** Moderación de opiniones en el panel: listar, aprobar o rechazar, y borrar. */
@RestController
@RequestMapping("/api/admin/opiniones")
public class OpinionAdminController {

    private final OpinionService servicio;
    private final com.cumples.backend.auditoria.RegistroActividad registro;

    public OpinionAdminController(OpinionService servicio, com.cumples.backend.auditoria.RegistroActividad registro) {
        this.servicio = servicio;
        this.registro = registro;
    }

    @GetMapping
    public List<OpinionService.OpinionAdminDto> listar() {
        return servicio.listarTodas();
    }

    @PatchMapping("/{id}/estado")
    public OpinionService.OpinionAdminDto moderar(@PathVariable Long id, @Valid @RequestBody Moderacion m,
                                                  @AuthenticationPrincipal Jwt jwt) {
        var r = servicio.moderar(id, m.estado(), jwt.getSubject());
        registro.registrar(jwt, "OPINION_MODERADA", "Opinión #" + id + " → " + m.estado());
        return r;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        servicio.eliminar(id, jwt.getSubject());
        registro.registrar(jwt, "OPINION_ELIMINADA", "Opinión #" + id);
    }

    public record Moderacion(@NotNull EstadoOpinion estado) { }
}
