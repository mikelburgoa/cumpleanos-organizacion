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
}
