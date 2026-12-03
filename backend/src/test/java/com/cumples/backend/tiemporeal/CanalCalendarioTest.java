package com.cumples.backend.tiemporeal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.cumples.backend.calendario.CalendarioCambiadoEvent;
import com.cumples.backend.tiemporeal.CanalPanelTest.EmisorFalso;

class CanalCalendarioTest {

    private final List<EmisorFalso> creados = new ArrayList<>();
    private final CanalCalendario canal = new CanalCalendario(() -> { EmisorFalso e = new EmisorFalso(); creados.add(e); return e; });

    @Test
    void avisaDelMesQueHaCambiadoYDeNadaMas() {
        canal.suscribir("1.1.1.1");
        canal.alCambiarCalendario(new CalendarioCambiadoEvent(YearMonth.of(2026, 12)));
        assertThat(creados.get(0).texto()).contains("event:calendario").contains("2026-12");
    }

    @Test
    void unaMismaIpNoPuedeAbrirMasDeTresConexiones() {
        for (int i = 0; i < 5; i++) canal.suscribir("6.6.6.6");
        canal.suscribir("2.2.2.2");

        assertThat(canal.conexionesAbiertas()).isEqualTo(CanalCalendario.MAX_POR_IP + 1);
        assertThat(creados.get(0).cerrado).isTrue();  // se cierran las más antiguas de esa IP
        assertThat(creados.get(1).cerrado).isTrue();
        assertThat(creados.get(5).cerrado).isFalse(); // la otra IP no se ve afectada
    }

    @Test
    void enTotalNuncaHayMasDeDoscientas() {
        for (int i = 0; i < CanalCalendario.MAX_CONEXIONES + 10; i++) canal.suscribir("10.0." + (i / 250) + "." + (i % 250));
        assertThat(canal.conexionesAbiertas()).isEqualTo(CanalCalendario.MAX_CONEXIONES);
    }
}
