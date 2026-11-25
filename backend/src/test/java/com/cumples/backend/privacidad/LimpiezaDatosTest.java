package com.cumples.backend.privacidad;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

import com.cumples.backend.auth.RestablecimientoPasswordRepository;
import com.cumples.backend.calendario.DiaBloqueadoRepository;
import com.cumples.backend.opinion.OpinionRepository;
import com.cumples.backend.solicitud.SolicitudRepository;

class LimpiezaDatosTest {

    private static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
    // "Hoy" fijo: 15 de junio de 2027 a mediodía en Madrid
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2027-06-15T10:00:00Z"), MADRID);

    @Test
    void calculaLasFechasLimiteSegunLosPlazos() {
        SolicitudRepository solicitudes = mock(SolicitudRepository.class);
        OpinionRepository opiniones = mock(OpinionRepository.class);
        DiaBloqueadoRepository dias = mock(DiaBloqueadoRepository.class);

        new LimpiezaDatos(solicitudes, opiniones, dias, mock(RestablecimientoPasswordRepository.class), RELOJ, 12, 3).ejecutar();

        Instant hace3Meses = LocalDate.of(2027, 3, 15).atStartOfDay(MADRID).toInstant();
        // Fiestas de hace más de 12 meses y descartadas de hace más de 3
        verify(solicitudes).anonimizarAntiguas(LimpiezaDatos.ANONIMO, LocalDate.of(2026, 6, 15), hace3Meses);
        verify(opiniones).borrarInvitacionesCaducadas(Instant.parse("2027-06-15T10:00:00Z"));
        verify(opiniones).borrarRechazadasAntiguas(eq(hace3Meses));
        verify(dias).borrarAnterioresA(LocalDate.of(2026, 6, 15));
    }

    @Test
    void losPlazosSeConfiguran() {
        SolicitudRepository solicitudes = mock(SolicitudRepository.class);
        new LimpiezaDatos(solicitudes, mock(OpinionRepository.class), mock(DiaBloqueadoRepository.class),
                mock(RestablecimientoPasswordRepository.class), RELOJ, 24, 1)
                .ejecutar();
        verify(solicitudes).anonimizarAntiguas(eq(LimpiezaDatos.ANONIMO), eq(LocalDate.of(2025, 6, 15)), any());
    }
}
