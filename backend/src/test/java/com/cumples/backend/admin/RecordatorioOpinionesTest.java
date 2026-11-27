package com.cumples.backend.admin;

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

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import com.cumples.backend.solicitud.EstadoSolicitud;
import com.cumples.backend.solicitud.Franja;
import com.cumples.backend.solicitud.Solicitud;
import com.cumples.backend.solicitud.SolicitudRepository;

class RecordatorioOpinionesTest {

    private static final Instant AHORA = Instant.parse("2027-03-02T09:00:00Z"); // 10:00 en Madrid
    private static final LocalDate HOY = LocalDate.of(2027, 3, 2);

    private final SolicitudRepository solicitudes = mock(SolicitudRepository.class);
    private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
    private final RecordatorioOpiniones recordatorio =
            new RecordatorioOpiniones(solicitudes, eventos, Clock.fixed(AHORA, ZoneId.of("Europe/Madrid")));

    private static Solicitud fiesta(String nombre, EstadoSolicitud estado) {
        Solicitud s = new Solicitud(HOY.minusDays(1), Franja.TARDE, "Cumple", nombre, "a@ejemplo.com", null, "es", AHORA);
        s.cambiarEstado(estado);
        return s;
    }

    @Test
    void lasConfirmadasPasadasSeDanPorRealizadasYSeAvisaUnaVez() {
        Solicitud confirmada = fiesta("Laura", EstadoSolicitud.CONFIRMADA);
        when(solicitudes.findByEstadoAndFechaEventoBefore(EstadoSolicitud.CONFIRMADA, HOY)).thenReturn(List.of(confirmada));
        when(solicitudes.pendientesDeAvisoOpinion(HOY, HOY.minusDays(30))).thenReturn(List.of(confirmada));

        RecordatorioOpiniones.Resultado r = recordatorio.ejecutar();

        assertThat(confirmada.getEstado()).isEqualTo(EstadoSolicitud.REALIZADA);
        assertThat(confirmada.getAvisoOpinionEn()).isEqualTo(AHORA); // no se volverá a avisar
        assertThat(r).isEqualTo(new RecordatorioOpiniones.Resultado(1, 1));
        ArgumentCaptor<Object> ev = ArgumentCaptor.forClass(Object.class);
        verify(eventos).publishEvent(ev.capture());
        assertThat(((RecordatorioOpiniones.OpinionesPendientes) ev.getValue()).fiestas())
                .containsExactly(new RecordatorioOpiniones.Fiesta(HOY.minusDays(1), "Laura"));
    }

    @Test
    void sinPendientesNoMandaEmail() {
        when(solicitudes.findByEstadoAndFechaEventoBefore(any(), any())).thenReturn(List.of());
        when(solicitudes.pendientesDeAvisoOpinion(any(), any())).thenReturn(List.of());
        recordatorio.ejecutar();
        verify(eventos, never()).publishEvent(any(Object.class));
    }
}
