package com.cumples.backend.opinion;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class TokenInvitacionTest {

    @Test
    void losTokensSonDistintosYConFormatoValido() {
        String a = TokenInvitacion.nuevo();
        String b = TokenInvitacion.nuevo();
        assertThat(a).isNotEqualTo(b);
        assertThat(TokenInvitacion.formatoValido(a)).isTrue();
    }

    @Test
    void elHashEsDeterministaYNoContieneElToken() {
        String t = TokenInvitacion.nuevo();
        assertThat(TokenInvitacion.hash(t)).isEqualTo(TokenInvitacion.hash(t)).hasSize(64).doesNotContain(t);
    }

    @Test
    void rechazaFormatosRaros() {
        assertThat(TokenInvitacion.formatoValido(null)).isFalse();
        assertThat(TokenInvitacion.formatoValido("corto")).isFalse();
        assertThat(TokenInvitacion.formatoValido("' OR 1=1 --aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa")).isFalse();
    }

    @Test
    void unaInvitacionSoloSeResponde_unaVezYAntesDeCaducar() {
        Instant ahora = Instant.parse("2030-01-01T10:00:00Z");
        Opinion o = new Opinion("hash", null, "Laura", ahora, ahora.plusSeconds(3600));
        assertThat(o.admiteRespuesta(ahora)).isTrue();
        assertThat(o.admiteRespuesta(ahora.plusSeconds(7200))).isFalse();

        o.responder("Laura", "Todo genial, repetiremos", 5, "es", ahora);
        assertThat(o.getEstado()).isEqualTo(EstadoOpinion.PENDIENTE);
        assertThat(o.admiteRespuesta(ahora)).isFalse();
    }
}
