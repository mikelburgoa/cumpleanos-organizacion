package com.cumples.backend.tiemporeal;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import jakarta.servlet.http.HttpServletResponse;

/** Conexión en directo del panel (requiere sesión: está bajo /api/admin). Ver {@link CanalPanel}. */
@RestController
public class EventosPanelController {

    private final CanalPanel canal;

    public EventosPanelController(CanalPanel canal) {
        this.canal = canal;
    }

    @GetMapping(value = "/api/admin/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter eventos(HttpServletResponse respuesta) {
        // Que ningún proxy guarde o retrase los eventos
        respuesta.setHeader("Cache-Control", "no-cache, no-transform");
        respuesta.setHeader("X-Accel-Buffering", "no");
        return canal.suscribir();
    }
}
