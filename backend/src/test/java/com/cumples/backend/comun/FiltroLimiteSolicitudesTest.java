package com.cumples.backend.comun;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

/** Hallazgo de la revisión de seguridad: el límite se saltaba codificando la ruta (%6c = l). */
class FiltroLimiteSolicitudesTest {

    private static String accion(String uri) {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", uri);
        return FiltroLimiteSolicitudes.accion(req);
    }

    @Test
    void lasRutasNormalesSeLimitan() {
        assertThat(accion("/api/auth/login")).isEqualTo("login");
        assertThat(accion("/api/public/solicitudes")).isEqualTo("solicitud");
        assertThat(accion("/api/public/opiniones/invitacion/abc")).isEqualTo("opinion");
    }

    @Test
    void codificarLetrasNoSaltaElLimite() {
        assertThat(accion("/api/auth/%6cogin")).isEqualTo("login");
        assertThat(accion("/api/public/solicitude%73")).isEqualTo("solicitud");
        assertThat(accion("/api/auth/recupera%72")).isEqualTo("recuperar");
        assertThat(accion("/api/public/opiniones/invitacio%6e/abc")).isEqualTo("opinion");
    }

    @Test
    void niParametrosNiBarrasDeMas() {
        assertThat(accion("/api/auth/login;x=1")).isEqualTo("login");
        assertThat(accion("/api/auth/login/")).isEqualTo("login");
        assertThat(accion("/api//auth/login")).isEqualTo("login");
    }

    @Test
    void soloSeLimitanLosEnvios() {
        assertThat(FiltroLimiteSolicitudes.accion(new MockHttpServletRequest("GET", "/api/auth/login"))).isNull();
        assertThat(accion("/api/public/fotos")).isNull();
    }
}
