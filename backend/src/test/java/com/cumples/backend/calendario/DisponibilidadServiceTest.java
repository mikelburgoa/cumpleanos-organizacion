package com.cumples.backend.calendario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;

class DisponibilidadServiceTest {

    private static final YearMonth DICIEMBRE = YearMonth.of(2026, 12);

    @Test
    void distingueFiestasCierresYFestivosSinEnseñarElMotivoPrivado() {
        DiaBloqueadoRepository dias = mock(DiaBloqueadoRepository.class);
        FestivoImportadoRepository festivos = mock(FestivoImportadoRepository.class);
        when(dias.findByFechaBetweenOrderByFecha(DICIEMBRE.atDay(1), DICIEMBRE.atEndOfMonth())).thenReturn(List.of(
                new DiaBloqueado(LocalDate.of(2026, 12, 5), "Fiesta confirmada", 7L),       // fiesta: no es un cierre
                new DiaBloqueado(LocalDate.of(2026, 12, 10), "Dentista de mi hija", null),  // cierre: motivo privado
                new DiaBloqueado(LocalDate.of(2026, 12, 25), "Navidad", null)));            // festivo
        when(festivos.findByFechaBetween(DICIEMBRE.atDay(1), DICIEMBRE.atEndOfMonth()))
                .thenReturn(List.of(new FestivoImportado(LocalDate.of(2026, 12, 25), "Navidad", Instant.now())));
        DisponibilidadService servicio = new DisponibilidadService(dias, festivos, Clock.system(ZoneId.of("Europe/Madrid")));

        assertThat(servicio.diasCerrados(DICIEMBRE)).containsExactly(
                new DisponibilidadService.Cerrado(LocalDate.of(2026, 12, 10), null),
                new DisponibilidadService.Cerrado(LocalDate.of(2026, 12, 25), "Navidad"));
    }
}
