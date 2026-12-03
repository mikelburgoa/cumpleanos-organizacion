package com.cumples.backend.tiemporeal;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.cumples.backend.comun.IpCliente;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Conexión en directo del calendario público. Ver {@link CanalCalendario}. */
@RestController
public class EventosCalendarioController {

    private final CanalCalendario canal;
    private final IpCliente ipCliente;

    public EventosCalendarioController(CanalCalendario canal, IpCliente ipCliente) {
        this.canal = canal;
        this.ipCliente = ipCliente;
    }

    @GetMapping(value = "/api/public/disponibilidad/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter eventos(HttpServletRequest peticion, HttpServletResponse respuesta) {
        respuesta.setHeader("Cache-Control", "no-cache, no-transform");
        respuesta.setHeader("X-Accel-Buffering", "no");
        return canal.suscribir(ipCliente.de(peticion));
    }
}
