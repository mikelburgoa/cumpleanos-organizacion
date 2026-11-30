package com.cumples.backend.seguridad;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.cumples.backend.comun.IpCliente;

class FiltroContextoLogTest {

    private final FiltroContextoLog filtro = new FiltroContextoLog(new IpCliente("True-Client-IP"));

    @Test
    void duranteLaPeticionElLogSabeLaIpYElId() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/public/precios");
        req.addHeader("True-Client-IP", "83.45.12.9");
        AtomicReference<String> ip = new AtomicReference<>();
        AtomicReference<String> id = new AtomicReference<>();

        filtro.doFilter(req, new MockHttpServletResponse(), (rq, rs) -> {
            ip.set(MDC.get(FiltroContextoLog.IP));
            id.set(MDC.get(FiltroContextoLog.PETICION));
        });

        assertThat(ip.get()).isEqualTo("83.45.12.9");
        assertThat(id.get()).matches("[0-9a-f]{8}");
        // Al terminar se limpia: el hilo atiende después a otro visitante
        assertThat(MDC.get(FiltroContextoLog.IP)).isNull();
        assertThat(MDC.get(FiltroContextoLog.PETICION)).isNull();
    }

    @Test
    void laIpNoPuedeMeterTextoEnLosLogs() {
        // Solo sobreviven caracteres de IP: ni saltos de línea ni espacios para fingir otra línea de log
        assertThat(FiltroContextoLog.ipLimpia("1.2.3.4\r\nINFO Acceso")).isEqualTo("1.2.3.4FAcce");
        assertThat(FiltroContextoLog.ipLimpia("2001:db8::1")).isEqualTo("2001:db8::1");
        assertThat(FiltroContextoLog.ipLimpia("")).isNull();
        assertThat(FiltroContextoLog.ipLimpia("x".repeat(10) + "1".repeat(100))).hasSize(64);
    }
}
