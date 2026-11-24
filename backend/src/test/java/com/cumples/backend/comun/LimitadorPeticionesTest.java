package com.cumples.backend.comun;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class LimitadorPeticionesTest {

    /** Reloj que podemos adelantar a mano. */
    static class RelojMovil extends Clock {
        Instant ahora = Instant.parse("2030-01-01T10:00:00Z");
        @Override public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return ahora; }
    }

    @Test
    void permiteCincoYBloqueaElSexto() {
        LimitadorPeticiones l = new LimitadorPeticiones(new RelojMovil());
        for (int i = 0; i < LimitadorPeticiones.MAXIMO; i++) assertThat(l.permitir("login", "1.2.3.4")).isTrue();
        assertThat(l.permitir("login", "1.2.3.4")).isFalse();
    }

    @Test
    void cadaIpYCadaAccionCuentanPorSeparado() {
        LimitadorPeticiones l = new LimitadorPeticiones(new RelojMovil());
        for (int i = 0; i < LimitadorPeticiones.MAXIMO; i++) l.permitir("login", "1.2.3.4");
        assertThat(l.permitir("login", "5.6.7.8")).isTrue();
        assertThat(l.permitir("solicitud", "1.2.3.4")).isTrue();
    }

    @Test
    void trasLaVentanaVuelveAPermitir() {
        RelojMovil reloj = new RelojMovil();
        LimitadorPeticiones l = new LimitadorPeticiones(reloj);
        for (int i = 0; i < LimitadorPeticiones.MAXIMO; i++) l.permitir("login", "1.2.3.4");
        reloj.ahora = reloj.ahora.plus(LimitadorPeticiones.VENTANA).plusSeconds(1);
        assertThat(l.permitir("login", "1.2.3.4")).isTrue();
    }
}
