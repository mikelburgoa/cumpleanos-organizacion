package com.cumples.backend.auditoria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.cumples.backend.comun.IpCliente;

class RegistroActividadTest {

    private final ActividadRepository repo = mock(ActividadRepository.class);
    private final RegistroActividad registro = new RegistroActividad(repo, new IpCliente(""),
            Clock.fixed(Instant.parse("2027-01-10T10:00:00Z"), ZoneOffset.UTC));

    @Test
    void guardaLaAccionSinSaltosDeLinea() {
        registro.registrar(1L, "SOLICITUD_ESTADO", "Solicitud #3\nACCESO falso");
        ArgumentCaptor<Actividad> a = ArgumentCaptor.forClass(Actividad.class);
        verify(repo).save(a.capture());
        assertThat(a.getValue().getAccion()).isEqualTo("SOLICITUD_ESTADO");
        assertThat(a.getValue().getDetalle()).isEqualTo("Solicitud #3 ACCESO falso"); // no se puede inventar otra línea
        assertThat(a.getValue().getIp()).isNull(); // fuera de una petición web no hay IP
    }

    @Test
    void siFallaElRegistroLaAccionSigue() {
        when(repo.save(any())).thenThrow(new IllegalStateException("BD caída"));
        assertThatCode(() -> registro.registrar(1L, "ACCESO", null)).doesNotThrowAnyException();
    }

    @Test
    void borraLoDeHaceMasDeUnAnio() {
        registro.limpiar();
        verify(repo).borrarAnterioresA(Instant.parse("2026-01-10T10:00:00Z"));
    }
}
