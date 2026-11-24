package com.cumples.backend.opinion;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/admin/opiniones")
public class OpinionAdminController {

    private final OpinionService servicio;

    public OpinionAdminController(OpinionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<OpinionService.OpinionAdminDto> listar() {
        return servicio.listarTodas();
    }

    @PostMapping("/invitaciones")
    @ResponseStatus(HttpStatus.CREATED)
    public OpinionService.Invitacion invitar(@Valid @RequestBody NuevaInvitacion i, @AuthenticationPrincipal Jwt jwt) {
        return servicio.invitar(i.nombre(), i.solicitudId(), jwt.getSubject());
    }

    @PatchMapping("/{id}/estado")
    public OpinionService.OpinionAdminDto moderar(@PathVariable Long id, @Valid @RequestBody Moderacion m,
                                                  @AuthenticationPrincipal Jwt jwt) {
        return servicio.moderar(id, m.estado(), jwt.getSubject());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        servicio.eliminar(id, jwt.getSubject());
    }

    public record NuevaInvitacion(@NotBlank @Size(max = 100) String nombre, Long solicitudId) { }

    public record Moderacion(@NotNull EstadoOpinion estado) { }
}
