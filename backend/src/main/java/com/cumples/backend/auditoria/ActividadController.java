package com.cumples.backend.auditoria;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ActividadController {

    private final RegistroActividad registro;

    public ActividadController(RegistroActividad registro) {
        this.registro = registro;
    }

    /** Las últimas acciones del panel, de la más reciente a la más antigua. */
    @GetMapping("/api/admin/actividad")
    public List<RegistroActividad.ActividadDto> recientes(@RequestParam(defaultValue = "100") int limite) {
        return registro.recientes(limite);
    }
}
