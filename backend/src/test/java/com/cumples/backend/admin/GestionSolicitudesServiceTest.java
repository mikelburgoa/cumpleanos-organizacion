package com.cumples.backend.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.cumples.backend.calendario.DiaBloqueado;
import com.cumples.backend.calendario.DiaBloqueadoRepository;
import com.cumples.backend.comun.ConflictoException;
import com.cumples.backend.solicitud.EstadoSolicitud;
import com.cumples.backend.solicitud.Franja;
import com.cumples.backend.solicitud.Solicitud;
import com.cumples.backend.solicitud.SolicitudRepository;

class GestionSolicitudesServiceTest {

    private static final LocalDate FECHA = LocalDate.of(2030, 6, 15);

    private SolicitudRepository solicitudes;
    private DiaBloqueadoRepository dias;
    private GestionSolicitudesService servicio;
    private Solicitud solicitud;

    @BeforeEach
    void preparar() {
        solicitudes = mock(SolicitudRepository.class);
        dias = mock(DiaBloqueadoRepository.class);
        servicio = new GestionSolicitudesService(solicitudes, dias, evento -> { });
        solicitud = new Solicitud(FECHA, Franja.TARDE, "Cumple de prueba", "Laura", null, "600111222", "es", Instant.now());
        ReflectionTestUtils.setField(solicitud, "id", 1L);
        when(solicitudes.findById(1L)).thenReturn(Optional.of(solicitud));
    }

    @Test
    void confirmarBloqueaElDia() {
        when(dias.findById(FECHA)).thenReturn(Optional.empty());
        when(dias.existsById(FECHA)).thenReturn(false);

        servicio.cambiarEstado(1L, EstadoSolicitud.CONFIRMADA, "admin");

        verify(dias).save(any(DiaBloqueado.class));
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.CONFIRMADA);
    }

    @Test
    void realizadaDirectamenteTambienBloqueaElDia() {
        when(dias.findById(FECHA)).thenReturn(Optional.empty());
        when(dias.existsById(FECHA)).thenReturn(false);

        servicio.cambiarEstado(1L, EstadoSolicitud.REALIZADA, "admin");

        verify(dias).save(any(DiaBloqueado.class));
    }

    @Test
    void noSePuedeConfirmarUnDiaOcupadoPorOtraFiesta() {
        when(dias.findById(FECHA)).thenReturn(Optional.of(new DiaBloqueado(FECHA, "Otra fiesta", 99L)));

        assertThatThrownBy(() -> servicio.cambiarEstado(1L, EstadoSolicitud.CONFIRMADA, "admin"))
                .isInstanceOf(ConflictoException.class).hasMessage("dia_ocupado");
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.NUEVA);
    }

    @Test
    void volverANuevaLiberaElDia() {
        solicitud.cambiarEstado(EstadoSolicitud.CONFIRMADA);

        servicio.cambiarEstado(1L, EstadoSolicitud.NUEVA, "admin");

        verify(dias).deleteBySolicitudId(1L);
    }

    @Test
    void pasarDeConfirmadaARealizadaMantieneElBloqueo() {
        solicitud.cambiarEstado(EstadoSolicitud.CONFIRMADA);

        servicio.cambiarEstado(1L, EstadoSolicitud.REALIZADA, "admin");

        verify(dias, never()).deleteBySolicitudId(any());
        verify(dias, never()).save(any());
    }

    @Test
    void lasNotasSeGuardanSinEspaciosYVaciasSeBorran() {
        assertThat(servicio.cambiarNotas(1L, "  Tarta sin gluten  ", "1").notas()).isEqualTo("Tarta sin gluten");
        assertThat(servicio.cambiarNotas(1L, "   ", "1").notas()).isNull();
    }

    @Test
    void eliminarUnaSolicitudLiberaSuDia() {
        when(solicitudes.existsById(1L)).thenReturn(true);
        servicio.eliminar(1L, "1");
        verify(dias).deleteBySolicitudId(1L);
        verify(solicitudes).deleteById(1L);
    }
}
