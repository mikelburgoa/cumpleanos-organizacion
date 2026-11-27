package com.cumples.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import com.cumples.backend.opinion.TokenInvitacion;

class DispositivosTest {

    private static final Instant AHORA = Instant.parse("2027-01-10T10:00:00Z");
    private final DispositivoConocidoRepository repo = mock(DispositivoConocidoRepository.class);
    private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
    private final Dispositivos dispositivos = new Dispositivos(repo, eventos, Clock.fixed(AHORA, ZoneOffset.UTC));
    private final AuthService.Acceso acceso = new AuthService.Acceso(null, 1L, "mikel@ejemplo.com", "Mikel");
    private static final String CHROME_WINDOWS = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0 Safari/537.36";

    @Test
    void unNavegadorNuevoAvisa() {
        when(repo.findByAdminIdAndHash(eq(1L), any())).thenReturn(Optional.empty());
        assertThat(dispositivos.comprobar(acceso, "id-aleatorio", CHROME_WINDOWS, "1.2.3.4")).isTrue();
        verify(repo).save(any(DispositivoConocido.class));
        verify(eventos).publishEvent(new Dispositivos.EntradaNueva("mikel@ejemplo.com", "Mikel", AHORA, "Chrome en Windows", "1.2.3.4"));
    }

    @Test
    void unNavegadorConocidoNoAvisaYSoloSeGuardaElHash() {
        DispositivoConocido conocido = new DispositivoConocido(1L, "x", "Chrome en Windows", AHORA);
        when(repo.findByAdminIdAndHash(1L, TokenInvitacion.hash("id-aleatorio"))).thenReturn(Optional.of(conocido));
        assertThat(dispositivos.comprobar(acceso, "id-aleatorio", CHROME_WINDOWS, "1.2.3.4")).isFalse();
        verify(eventos, never()).publishEvent(any(Object.class));
    }

    @Test
    void describeLosNavegadoresHabituales() {
        assertThat(Dispositivos.describir(CHROME_WINDOWS)).isEqualTo("Chrome en Windows");
        assertThat(Dispositivos.describir("Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Mobile/15E148 Safari/604.1"))
                .isEqualTo("Safari en iPhone");
        assertThat(Dispositivos.describir(null)).isEqualTo("Navegador desconocido");
    }
}
