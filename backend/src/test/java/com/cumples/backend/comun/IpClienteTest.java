package com.cumples.backend.comun;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class IpClienteTest {

    private static MockHttpServletRequest peticion() {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setRemoteAddr("10.0.0.1"); // IP del proxy
        req.addHeader("X-Forwarded-For", "6.6.6.6"); // inventada por un atacante
        return req;
    }

    @Test
    void sinCabeceraConfiguradaUsaLaIpDeLaConexion() {
        assertThat(new IpCliente("").de(peticion())).isEqualTo("10.0.0.1");
    }

    @Test
    void nuncaSeFiaDeXForwardedFor() {
        assertThat(new IpCliente("").de(peticion())).isNotEqualTo("6.6.6.6");
        assertThat(new IpCliente("True-Client-IP").de(peticion())).isNotEqualTo("6.6.6.6");
    }

    @Test
    void conCabeceraConfiguradaUsaLaDeCloudflare() {
        MockHttpServletRequest req = peticion();
        req.addHeader("True-Client-IP", "81.40.1.2");
        assertThat(new IpCliente("True-Client-IP").de(req)).isEqualTo("81.40.1.2");
    }

    @Test
    void siFaltaLaCabeceraVuelveALaIpDeLaConexion() {
        assertThat(new IpCliente("True-Client-IP").de(peticion())).isEqualTo("10.0.0.1");
    }
}
