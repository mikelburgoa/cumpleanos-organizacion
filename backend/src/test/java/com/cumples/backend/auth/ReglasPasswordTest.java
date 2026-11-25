package com.cumples.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ReglasPasswordTest {

    @Test
    void aceptaUnaContraseñaNormal() {
        assertThat(ReglasPassword.problema("sirenas y piratas 2027")).isNull();
    }

    @Test
    void rechazaLasCortas() {
        assertThat(ReglasPassword.problema("corta123")).isEqualTo("password_demasiado_corta");
        assertThat(ReglasPassword.problema(null)).isEqualTo("password_demasiado_corta");
    }

    @Test
    void rechazaMasDe72Bytes() {
        // 40 caracteres con tilde = 80 bytes en UTF-8: BCrypt ignoraría el final
        assertThat(ReglasPassword.problema("á".repeat(40))).isEqualTo("password_demasiado_larga");
    }

    @Test
    void rechazaEspaciosAlPrincipioOAlFinal() {
        assertThat(ReglasPassword.problema(" contraseña larga ")).isEqualTo("password_espacios_extremos");
    }
}
