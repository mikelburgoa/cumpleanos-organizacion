package com.cumples.backend.admin;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** Botón «Pedir opinión» de una solicitud realizada (ver {@link PedirOpinionService}). */
@RestController
@RequestMapping("/api/admin/solicitudes")
public class PedirOpinionController {

    private final PedirOpinionService servicio;
    private final com.cumples.backend.auditoria.RegistroActividad registro;

    public PedirOpinionController(PedirOpinionService servicio, com.cumples.backend.auditoria.RegistroActividad registro) {
        this.servicio = servicio;
        this.registro = registro;
    }

    @PostMapping("/{id}/pedir-opinion")
    public PedirOpinionService.Resultado pedir(@PathVariable Long id, @Valid @RequestBody Peticion p,
                                               @AuthenticationPrincipal Jwt jwt) {
        var r = servicio.pedir(id, p.canal(), jwt.getSubject());
        registro.registrar(jwt, "OPINION_PEDIDA", "Solicitud #" + id + " por " + p.canal());
        return r;
    }

    public record Peticion(@NotNull PedirOpinionService.Canal canal) { }
}
