package com.cumples.backend.calendario;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cumples.backend.comun.PeticionInvalidaException;

/** Calendario público: días ocupados y cerrados de un mes, y sábados libres para la portada. */
@RestController
@RequestMapping("/api/public/disponibilidad")
public class DisponibilidadController {

    private final DisponibilidadService servicio;

    public DisponibilidadController(DisponibilidadService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public DisponibilidadMes delMes(@RequestParam String mes) {
        YearMonth ym;
        try {
            ym = YearMonth.parse(mes);
        } catch (DateTimeParseException e) {
            throw new PeticionInvalidaException("mes_invalido");
        }
        if (!servicio.mesPermitido(ym)) {
            throw new PeticionInvalidaException("mes_fuera_de_rango");
        }
        return new DisponibilidadMes(ym.toString(), servicio.hoy(), servicio.diasOcupados(ym), servicio.diasCerrados(ym));
    }

    /** Para la etiqueta de sábados libres de la portada. */
    @GetMapping("/sabados")
    public DisponibilidadService.ResumenSabados sabados() {
        return servicio.resumenSabados();
    }

    /** ocupados: todos los días no disponibles; cerrados: cuáles de ellos son cierres o festivos (el resto, fiestas). */
    public record DisponibilidadMes(String mes, LocalDate hoy, List<LocalDate> ocupados, List<DisponibilidadService.Cerrado> cerrados) { }
}
