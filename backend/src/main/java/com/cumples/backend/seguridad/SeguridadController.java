package com.cumples.backend.seguridad;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SeguridadController {

    private final RegistroSeguridad registro;

    public SeguridadController(RegistroSeguridad registro) {
        this.registro = registro;
    }

    /** Eventos de seguridad de los últimos días (máx. 500 filas) y totales por tipo. */
    @GetMapping("/api/admin/seguridad")
    public RegistroSeguridad.Informe informe(@RequestParam(defaultValue = "7") int dias) {
        return registro.informe(dias);
    }
}
