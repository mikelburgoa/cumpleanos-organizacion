package com.cumples.backend.calendario;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.time.YearMonth;

import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class AvisoCambioDiaTest {

    @Test
    void bloquearOLiberarUnDiaAvisaDeSuMes() {
        ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
        new AvisoCambioDia(eventos).alCambiar(new DiaBloqueado(LocalDate.of(2026, 12, 19), "Fiesta confirmada", 7L));
        verify(eventos).publishEvent(new CalendarioCambiadoEvent(YearMonth.of(2026, 12)));
    }
}
