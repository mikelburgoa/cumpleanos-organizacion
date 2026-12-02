package com.cumples.backend.opinion;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Opiniones en la web: las aprobadas y el formulario de una invitación (con límite por IP al enviar). */
@RestController
@RequestMapping("/api/public/opiniones")
public class OpinionPublicController {

    private final OpinionService servicio;

    public OpinionPublicController(OpinionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<OpinionService.OpinionPublicaDto> aprobadas() {
        return servicio.aprobadas();
    }

    /** Comprueba el enlace antes de mostrar el formulario. */
    @GetMapping("/invitacion/{token}")
    public Map<String, String> invitacion(@PathVariable String token) {
        return Map.of("nombre", servicio.nombreInvitado(token));
    }

    @PostMapping("/invitacion/{token}")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> responder(@PathVariable String token, @Valid @RequestBody Respuesta r) {
        servicio.responder(token, r.autor(), r.texto(), r.estrellas(), r.idioma());
        return Map.of("estado", "recibida");
    }

    public record Respuesta(
            @NotBlank @Size(min = 2, max = 100) String autor,
            @NotBlank @Size(min = 10, max = 1000) String texto,
            @NotNull @Min(1) @Max(5) Integer estrellas,
            @AssertTrue Boolean consiente,
            @Pattern(regexp = "^(es|ca)$") String idioma) { }
}
