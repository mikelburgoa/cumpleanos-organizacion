package com.cumples.backend.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.MDC;

class RegistroSeguridadTest {

    private final EventoSeguridadRepository repo = mock(EventoSeguridadRepository.class);
    private final Alertas alertas = mock(Alertas.class);
    private final RegistroSeguridad registro = new RegistroSeguridad(repo, alertas,
            Clock.fixed(Instant.parse("2027-01-10T10:00:00Z"), ZoneOffset.UTC));

    @AfterEach
    void limpiarMdc() { MDC.clear(); }

    @SuppressWarnings("unchecked")
    private List<EventoSeguridad> guardados() {
        ArgumentCaptor<List<EventoSeguridad>> lista = ArgumentCaptor.forClass(List.class);
        verify(repo).saveAll(lista.capture());
        return lista.getValue();
    }

    @Test
    void losEventosIgualesSeJuntanEnUnaFila() {
        MDC.put(FiltroContextoLog.IP, "1.2.3.4");
        for (int i = 0; i < 50; i++) registro.evento(TipoEvento.LIMITE_SUPERADO, "login");
        registro.evento(TipoEvento.LIMITE_SUPERADO, "solicitud");
        registro.volcar();

        List<EventoSeguridad> filas = guardados();
        assertThat(filas).hasSize(2);
        EventoSeguridad login = filas.stream().filter(e -> "login".equals(e.getDetalle())).findFirst().orElseThrow();
        assertThat(login.getVeces()).isEqualTo(50);
        assertThat(login.getIp()).isEqualTo("1.2.3.4"); // la IP sale del contexto de la petición
    }

    @Test
    void unEscanerQuePruebaMilRutasEsUnaSolaFila() {
        for (int i = 0; i < 1000; i++) registro.anotar(TipoEvento.RUTA_NO_PERMITIDA, "6.6.6.6", "GET /ruta" + i);
        registro.volcar();

        List<EventoSeguridad> filas = guardados();
        assertThat(filas).hasSize(1);
        assertThat(filas.get(0).getVeces()).isEqualTo(1000);
        assertThat(filas.get(0).getDetalle()).isEqualTo("GET /ruta999"); // guarda el último ejemplo
    }

    @Test
    void unAtaqueMasivoNoLlenaLaBaseDeDatos() {
        for (int i = 0; i < RegistroSeguridad.MAX_FILAS_POR_MINUTO + 700; i++) {
            registro.anotar(TipoEvento.LOGIN_FALLIDO, "10.0.0." + (i % 250), "motivo " + i);
        }
        registro.volcar();

        List<EventoSeguridad> filas = guardados();
        assertThat(filas).hasSize(RegistroSeguridad.MAX_FILAS_POR_MINUTO + 1);
        EventoSeguridad resto = filas.stream().filter(e -> e.getTipo() == TipoEvento.EVENTOS_DESCARTADOS).findFirst().orElseThrow();
        assertThat(resto.getVeces()).isEqualTo(700); // no se pierde la cuenta
    }

    @Test
    void nadiePuedeInventarLineasNiMeterTextoEnLaIp() {
        registro.anotar(TipoEvento.LOGIN_FALLIDO, "1.2.3.4\nFALSO", "motivo\r\nACCESO correcto");
        registro.volcar();

        EventoSeguridad e = guardados().get(0);
        assertThat(e.getDetalle()).doesNotContain("\n").doesNotContain("\r");
        assertThat(e.getIp()).isEqualTo("1.2.3.4FA"); // solo caracteres de IP (F y A son hexadecimales, válidas en IPv6)
    }

    @Test
    void trasVolcarSeEmpiezaDeCeroYSeRevisanLasAlertas() {
        registro.anotar(TipoEvento.TOKEN_FALSO, "1.1.1.1", "GET /api/admin/solicitudes");
        registro.volcar();
        verify(alertas).revisar(anyList());

        registro.volcar(); // nada nuevo: no se guarda nada más
        verify(repo).saveAll(any()); // una sola vez en total
    }

    @Test
    void siLaBaseDeDatosFallaLaWebSigue() {
        when(repo.saveAll(any())).thenThrow(new IllegalStateException("BD caída"));
        registro.anotar(TipoEvento.LOGIN_FALLIDO, "1.1.1.1", "x");
        assertThatCode(registro::volcar).doesNotThrowAnyException();
        verify(alertas).revisar(anyList()); // los avisos siguen funcionando aunque no se haya guardado
    }

    @Test
    void sinEventosNoSeTocaLaBaseDeDatos() {
        registro.volcar();
        verify(repo, never()).saveAll(any());
    }

    @Test
    void borraLoDeHaceMasDeUnAnio() {
        registro.limpiar();
        verify(repo).borrarAnterioresA(Instant.parse("2026-01-10T10:00:00Z"));
    }
}
