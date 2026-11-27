package com.cumples.backend.calendario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.cumples.backend.comun.PeticionInvalidaException;

class FestivosServiceTest {

    private static FestivosService.DiaNager dia(String fecha, String nombre, boolean global, List<String> regiones) {
        return new FestivosService.DiaNager(LocalDate.parse(fecha), nombre, global, regiones);
    }

    @Test
    void seQuedaConLosNacionalesYLosDeBaleares() {
        FestivosService.DiaNager[] dias = {
            dia("2027-12-25", "Navidad", true, null),
            dia("2027-03-01", "Día de las Illes Balears", false, List.of("ES-IB")),
            dia("2027-04-23", "San Jorge", false, List.of("ES-AR")),
            dia("2027-03-29", "Lunes de Pascua", false, List.of("ES-CT", "ES-IB"))
        };
        assertThat(FestivosService.filtrar(dias, "ES-IB")).containsExactly(
                new FestivosService.Festivo(LocalDate.parse("2027-03-01"), "Día de las Illes Balears"),
                new FestivosService.Festivo(LocalDate.parse("2027-03-29"), "Lunes de Pascua"),
                new FestivosService.Festivo(LocalDate.parse("2027-12-25"), "Navidad"));
    }

    @Test
    void unaFechaRepetidaSaleUnaVez() {
        FestivosService.DiaNager[] dias = { dia("2027-01-06", "Epifanía", true, null), dia("2027-01-06", "Reyes", false, List.of("ES-IB")) };
        assertThat(FestivosService.filtrar(dias, "ES-IB")).hasSize(1);
        assertThat(FestivosService.filtrar(null, "ES-IB")).isEmpty();
    }

    @Test
    void rechazaAniosAbsurdosSinLlamarALaApi() {
        assertThatThrownBy(() -> new FestivosService("ES-IB").de(1800))
                .isInstanceOf(PeticionInvalidaException.class).hasMessage("anio_invalido");
    }
}
