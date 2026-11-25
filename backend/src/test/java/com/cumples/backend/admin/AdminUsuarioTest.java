package com.cumples.backend.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class AdminUsuarioTest {

    private final Instant ahora = Instant.parse("2030-01-01T10:00:00Z");

    @Test
    void seBloqueaTrasCincoFallosSeguidos() {
        AdminUsuario a = new AdminUsuario("Marta@Example.com", "Marta", "hash", ahora);
        for (int i = 0; i < 4; i++) a.registrarFallo(ahora);
        assertThat(a.estaBloqueado(ahora)).isFalse();

        a.registrarFallo(ahora);
        assertThat(a.estaBloqueado(ahora)).isTrue();
        assertThat(a.estaBloqueado(ahora.plus(AdminUsuario.DURACION_BLOQUEO).plusSeconds(1))).isFalse();
    }

    @Test
    void unAccesoCorrectoReiniciaLosFallos() {
        AdminUsuario a = new AdminUsuario("marta@example.com", "Marta", "hash", ahora);
        for (int i = 0; i < 4; i++) a.registrarFallo(ahora);
        a.registrarAcceso(ahora);
        a.registrarFallo(ahora);
        assertThat(a.estaBloqueado(ahora)).isFalse();
    }

    @Test
    void elEmailSeGuardaEnMinusculas() {
        assertThat(new AdminUsuario("  Marta@Example.COM ", "Marta", "hash", ahora).getEmail()).isEqualTo("marta@example.com");
    }

    @Test
    void cambiarLaContraseñaInvalidaLosTokensAnteriores() {
        java.time.Instant t0 = java.time.Instant.parse("2027-01-10T10:00:00Z");
        AdminUsuario a = new AdminUsuario("marta@ejemplo.com", "Marta", "hash", t0);
        org.assertj.core.api.Assertions.assertThat(a.tokenVigente(t0)).isTrue();

        java.time.Instant cambio = java.time.Instant.parse("2027-01-10T12:00:00.750Z");
        a.cambiarPassword("hash2", cambio);

        org.assertj.core.api.Assertions.assertThat(a.tokenVigente(t0)).isFalse();
        // El token nuevo se emite con la hora del cambio redondeada al segundo: debe valer
        org.assertj.core.api.Assertions.assertThat(a.tokenVigente(java.time.Instant.parse("2027-01-10T12:00:00Z"))).isTrue();
        org.assertj.core.api.Assertions.assertThat(a.tokenVigente(null)).isFalse();
    }

    @Test
    void cambiarLaContraseñaDesbloqueaLaCuenta() {
        java.time.Instant ahora = java.time.Instant.parse("2027-01-10T10:00:00Z");
        AdminUsuario a = new AdminUsuario("marta@ejemplo.com", "Marta", "hash", ahora);
        for (int i = 0; i < AdminUsuario.MAX_INTENTOS; i++) a.registrarFallo(ahora);
        org.assertj.core.api.Assertions.assertThat(a.estaBloqueado(ahora)).isTrue();
        a.cambiarPassword("hash2", ahora);
        org.assertj.core.api.Assertions.assertThat(a.estaBloqueado(ahora)).isFalse();
    }
}
