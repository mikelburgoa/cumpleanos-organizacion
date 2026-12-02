package com.cumples.backend.contenido;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.cumples.backend.auditoria.RegistroActividad;

import jakarta.validation.Valid;

/** Precios orientativos y preguntas frecuentes: lectura pública y edición desde el panel. */
@RestController
public class ContenidoController {

    private final ContenidoService servicio;
    private final RegistroActividad registro;

    public ContenidoController(ContenidoService servicio, RegistroActividad registro) {
        this.servicio = servicio;
        this.registro = registro;
    }

    @GetMapping("/api/public/precios")
    public ContenidoService.Precios preciosPublicos() {
        return servicio.preciosPublicos();
    }

    @GetMapping("/api/public/preguntas")
    public List<ContenidoService.Pregunta> preguntasPublicas() {
        return servicio.preguntas();
    }

    @GetMapping("/api/admin/precios")
    public ContenidoService.Precios precios() {
        return servicio.precios();
    }

    @PutMapping("/api/admin/precios")
    public ContenidoService.Precios guardarPrecios(@Valid @RequestBody ContenidoService.Precios p, @AuthenticationPrincipal Jwt jwt) {
        ContenidoService.Precios r = servicio.guardarPrecios(p);
        registro.registrar(jwt, "PRECIOS_CAMBIADOS", p.publicados() ? "Publicados en la web" : "Sin publicar");
        return r;
    }

    @GetMapping("/api/admin/preguntas")
    public List<ContenidoService.Pregunta> preguntas() {
        return servicio.preguntas();
    }

    @PutMapping("/api/admin/preguntas")
    public List<ContenidoService.Pregunta> guardarPreguntas(@Valid @RequestBody ContenidoService.Preguntas p, @AuthenticationPrincipal Jwt jwt) {
        List<ContenidoService.Pregunta> r = servicio.guardarPreguntas(p.preguntas());
        registro.registrar(jwt, "FAQ_CAMBIADAS", r.size() + " preguntas");
        return r;
    }
}
