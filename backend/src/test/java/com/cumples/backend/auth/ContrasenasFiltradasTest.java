package com.cumples.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ContrasenasFiltradasTest {

    @Test
    void elHashEsElSha1EnMayusculas() {
        // SHA-1 de "password", el ejemplo clásico
        assertThat(ContrasenasFiltradas.sha1("password")).isEqualTo("5BAA61E4C9B93F3F0682250B6CF8331B7EE68FD8");
    }

    @Test
    void detectaElSufijoEnLaRespuestaDeHibp() {
        String respuesta = "1E4C9B93F3F0682250B6CF8331B7EE68FD8:10434004\r\n0018A45C4D1DEF81644B54AB7F969B88D65:0\r\n";
        assertThat(ContrasenasFiltradas.apareceEn(respuesta, "1E4C9B93F3F0682250B6CF8331B7EE68FD8")).isTrue();
    }

    @Test
    void lasEntradasDeRellenoConCeroNoCuentan() {
        String respuesta = "0018A45C4D1DEF81644B54AB7F969B88D65:0\r\n";
        assertThat(ContrasenasFiltradas.apareceEn(respuesta, "0018A45C4D1DEF81644B54AB7F969B88D65")).isFalse();
    }

    @Test
    void siNoApareceNoEstaFiltrada() {
        assertThat(ContrasenasFiltradas.apareceEn("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA:5", "BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB")).isFalse();
        assertThat(ContrasenasFiltradas.apareceEn(null, "BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB")).isFalse();
    }

    @Test
    void desactivadaNoConsultaNada() {
        assertThat(new ContrasenasFiltradas(false).filtrada("password")).isFalse();
    }
}
