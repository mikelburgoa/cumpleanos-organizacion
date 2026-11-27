package com.cumples.backend.calendario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.cumples.backend.comun.ServicioNoDisponibleException;

class FestivosAutomaticosTest {

    private static final LocalDate NAVIDAD = LocalDate.of(2026, 12, 25);
    private static final LocalDate SAN_ESTEBAN = LocalDate.of(2026, 12, 26);

    private FestivosService festivos;
    private FestivoImportadoRepository importados;
    private DiaBloqueadoRepository dias;
    private FestivosAutomaticos automaticos;

    @BeforeEach
    void preparar() {
        festivos = mock(FestivosService.class);
        importados = mock(FestivoImportadoRepository.class);
        dias = mock(DiaBloqueadoRepository.class);
        Clock reloj = Clock.fixed(Instant.parse("2026-11-27T10:00:00Z"), ZoneId.of("Europe/Madrid"));
        automaticos = new FestivosAutomaticos(festivos, importados, dias, reloj, true);
        when(festivos.de(2027)).thenReturn(List.of());
    }

    @Test
    void bloqueaLosFestivosConSuNombre() {
        when(festivos.de(2026)).thenReturn(List.of(
                new FestivosService.Festivo(LocalDate.of(2026, 10, 12), "Fiesta Nacional de España"), // ya pasó
                new FestivosService.Festivo(NAVIDAD, "Navidad")));

        assertThat(automaticos.ejecutar()).isEqualTo(1);

        ArgumentCaptor<DiaBloqueado> dia = ArgumentCaptor.forClass(DiaBloqueado.class);
        verify(dias).save(dia.capture());
        assertThat(dia.getValue().getFecha()).isEqualTo(NAVIDAD);
        assertThat(dia.getValue().getMotivo()).isEqualTo("Navidad");
        verify(importados).save(any(FestivoImportado.class));
    }

    @Test
    void unFestivoLiberadoNoSeVuelveABloquear() {
        when(festivos.de(2026)).thenReturn(List.of(new FestivosService.Festivo(NAVIDAD, "Navidad")));
        when(importados.existsById(NAVIDAD)).thenReturn(true);
        assertThat(automaticos.ejecutar()).isZero();
        verify(dias, never()).save(any());
    }

    @Test
    void siElDiaYaEstaOcupadoNoLoTocaPeroLoApunta() {
        when(festivos.de(2026)).thenReturn(List.of(new FestivosService.Festivo(SAN_ESTEBAN, "San Esteban")));
        when(dias.existsById(SAN_ESTEBAN)).thenReturn(true); // por ejemplo, una fiesta confirmada
        assertThat(automaticos.ejecutar()).isZero();
        verify(dias, never()).save(any());
        verify(importados).save(any(FestivoImportado.class));
    }

    @Test
    void siLaApiNoRespondeNoFallaYReintentaraLuego() {
        when(festivos.de(2026)).thenThrow(new ServicioNoDisponibleException("festivos_no_disponibles"));
        assertThat(automaticos.ejecutar()).isZero();
        verify(importados, never()).save(any());
    }
}
