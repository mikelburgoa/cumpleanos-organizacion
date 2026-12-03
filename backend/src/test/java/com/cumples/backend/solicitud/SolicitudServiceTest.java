package com.cumples.backend.solicitud;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.cumples.backend.calendario.DisponibilidadService;
import com.cumples.backend.contenido.ContenidoService;
import com.cumples.backend.opinion.TokenInvitacion;

class SolicitudServiceTest {

    private final SolicitudRepository repo = mock(SolicitudRepository.class);
    private final DisponibilidadService disponibilidad = mock(DisponibilidadService.class);
    private final ContenidoService contenido = mock(ContenidoService.class);
    private final SolicitudService servicio = new SolicitudService(repo, disponibilidad,
            Clock.fixed(Instant.parse("2026-12-03T10:00:00Z"), ZoneOffset.UTC), evento -> { }, contenido);

    private static NuevaSolicitudRequest peticion(String web) {
        return new NuevaSolicitudRequest(LocalDate.of(2026, 12, 19), Franja.TARDE, "Cumpleaños de sirenas para Laura",
                "Laura", "laura@ejemplo.com", null, true, "es", web);
    }

    @Test
    void alEnviarSeDaUnReciboYSoloSeGuardaSuHash() {
        when(disponibilidad.mesPermitido(any())).thenReturn(true);
        when(disponibilidad.estaLibre(any())).thenReturn(true);
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        when(contenido.estimar(any(), any(), any())).thenReturn(new ContenidoService.Estimacion(null, null, null));

        String recibo = servicio.crear(peticion(null));

        ArgumentCaptor<Solicitud> guardada = ArgumentCaptor.forClass(Solicitud.class);
        verify(repo).save(guardada.capture());
        assertThat(TokenInvitacion.formatoValido(recibo)).isTrue();
        assertThat(guardada.getValue().getReciboHash()).isEqualTo(TokenInvitacion.hash(recibo)).isNotEqualTo(recibo);
    }

    @Test
    void alBotTambienSeLeDaUnReciboPeroNoSeGuardaNada() {
        String recibo = servicio.crear(peticion("http://spam.example"));
        assertThat(TokenInvitacion.formatoValido(recibo)).isTrue();
        verify(repo, never()).save(any());
    }

    @Test
    void unaSolicitudEnCursoSigueActiva() {
        Solicitud s = new Solicitud(LocalDate.of(2026, 12, 19), Franja.TARDE, "m", "Laura", null, null, "es", Instant.now());
        when(repo.findByReciboHash(TokenInvitacion.hash("A".repeat(43)))).thenReturn(Optional.of(s));
        assertThat(servicio.estadoRecibo("A".repeat(43))).isTrue();
    }

    @Test
    void descartadaEliminadaOInventadaYaNoEstaActiva() {
        Solicitud s = new Solicitud(LocalDate.of(2026, 12, 19), Franja.TARDE, "m", "Laura", null, null, "es", Instant.now());
        s.cambiarEstado(EstadoSolicitud.DESCARTADA);
        when(repo.findByReciboHash(TokenInvitacion.hash("B".repeat(43)))).thenReturn(Optional.of(s));
        when(repo.findByReciboHash(TokenInvitacion.hash("C".repeat(43)))).thenReturn(Optional.empty());

        assertThat(servicio.estadoRecibo("B".repeat(43))).isFalse(); // descartada
        assertThat(servicio.estadoRecibo("C".repeat(43))).isFalse(); // eliminada o inventada
    }

    @Test
    void unReciboConFormatoRaroNiSiquieraLlegaALaBaseDeDatos() {
        assertThat(servicio.estadoRecibo("<script>")).isFalse();
        assertThat(servicio.estadoRecibo(null)).isFalse();
        verify(repo, never()).findByReciboHash(any());
    }
}
