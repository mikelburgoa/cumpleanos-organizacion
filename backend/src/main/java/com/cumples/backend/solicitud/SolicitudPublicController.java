package com.cumples.backend.solicitud;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

/** Formulario público de presupuesto. Tiene límite por IP (ver {@link com.cumples.backend.comun.FiltroLimiteSolicitudes}). */
@RestController
@RequestMapping("/api/public/solicitudes")
public class SolicitudPublicController {

    private final SolicitudService servicio;

    public SolicitudPublicController(SolicitudService servicio) {
        this.servicio = servicio;
    }

    /** No devolvemos el id: el público no necesita saber cuántas solicitudes hay. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> crear(@Valid @RequestBody NuevaSolicitudRequest peticion) {
        servicio.crear(peticion);
        return Map.of("estado", "recibida");
    }
}
