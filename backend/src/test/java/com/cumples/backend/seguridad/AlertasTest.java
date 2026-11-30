package com.cumples.backend.seguridad;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.cumples.backend.email.EnvioEmail;

class AlertasTest {

    /** Reloj que se puede adelantar a mano. */
    static class RelojManual extends Clock {
        Instant ahora = Instant.parse("2027-01-10T10:00:00Z");
        @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return ahora; }
        void avanzar(Duration d) { ahora = ahora.plus(d); }
    }

    private final EnvioEmail email = mock(EnvioEmail.class);
    private final RelojManual reloj = new RelojManual();
    private final Alertas alertas = new Alertas(email, "admin@ejemplo.com", "https://panel", reloj);

    private Agregado evento(TipoEvento tipo, String ip, int veces) {
        return new Agregado(tipo, ip, "detalle", reloj.ahora, reloj.ahora, veces);
    }

    @Test
    void unErrorMandaUnEmail() {
        alertas.revisar(List.of(evento(TipoEvento.ERROR_APLICACION, null, 1)));
        verify(email).enviar(eq("admin@ejemplo.com"), eq("1 error en la web"), anyString(), anyString());
    }

    @Test
    void losErroresSeguidosNoSaturanElCorreo() {
        alertas.revisar(List.of(evento(TipoEvento.ERROR_APLICACION, null, 1)));
        for (int i = 0; i < 10; i++) { // 10 minutos más con errores
            reloj.avanzar(Duration.ofMinutes(1));
            alertas.revisar(List.of(evento(TipoEvento.ERROR_APLICACION, null, 2)));
        }
        verify(email, times(1)).enviar(anyString(), anyString(), anyString(), anyString());

        reloj.avanzar(Duration.ofMinutes(5)); // pasan los 15 minutos: llega el resumen de los acumulados
        alertas.revisar(List.of());
        verify(email).enviar(anyString(), eq("20 errores en la web"), anyString(), anyString());
    }

    @Test
    void pocosIntentosSospechososNoAvisan() {
        alertas.revisar(List.of(evento(TipoEvento.LOGIN_FALLIDO, "1.1.1.1", 5), evento(TipoEvento.TOKEN_CADUCADO, "2.2.2.2", 100),
                evento(TipoEvento.RUTA_NO_PERMITIDA, "3.3.3.3", 500))); // caducados y escáneres no cuentan como ataque
        verify(email, never()).enviar(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void muchosIntentosEnPocoTiempoAvisanConLaIp() {
        for (int i = 0; i < 3; i++) {
            alertas.revisar(List.of(evento(TipoEvento.LIMITE_SUPERADO, "6.6.6.6", 10)));
            reloj.avanzar(Duration.ofMinutes(1));
        }
        verify(email).enviar(anyString(), contains("Posible ataque: 30"), contains("6.6.6.6 (30)"), anyString());
    }

    @Test
    void losIntentosAntiguosSalenDeLaVentana() {
        alertas.revisar(List.of(evento(TipoEvento.LOGIN_FALLIDO, "1.1.1.1", 20)));
        reloj.avanzar(Duration.ofMinutes(11));
        alertas.revisar(List.of(evento(TipoEvento.LOGIN_FALLIDO, "1.1.1.1", 20)));
        verify(email, never()).enviar(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void unAtaqueLargoSoloAvisaUnaVezPorHora() {
        for (int i = 0; i < 30; i++) {
            alertas.revisar(List.of(evento(TipoEvento.LOGIN_FALLIDO, "1.1.1.1", 50)));
            reloj.avanzar(Duration.ofMinutes(1));
        }
        verify(email, times(1)).enviar(anyString(), contains("Posible ataque"), anyString(), anyString());
    }
}
