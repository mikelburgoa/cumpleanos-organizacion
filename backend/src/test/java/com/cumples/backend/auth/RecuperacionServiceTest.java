package com.cumples.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.cumples.backend.admin.AdminUsuario;
import com.cumples.backend.admin.AdminUsuarioRepository;
import com.cumples.backend.comun.PeticionInvalidaException;
import com.cumples.backend.opinion.TokenInvitacion;

class RecuperacionServiceTest {

    private static final Instant AHORA = Instant.parse("2027-03-01T10:00:00Z");

    private AdminUsuarioRepository admins;
    private RestablecimientoPasswordRepository enlaces;
    private PasswordEncoder encoder;
    private ApplicationEventPublisher eventos;
    private ContrasenasFiltradas filtradas;
    private RecuperacionService servicio;
    private AdminUsuario mikel;

    @BeforeEach
    void preparar() {
        admins = mock(AdminUsuarioRepository.class);
        enlaces = mock(RestablecimientoPasswordRepository.class);
        encoder = mock(PasswordEncoder.class);
        eventos = mock(ApplicationEventPublisher.class);
        filtradas = mock(ContrasenasFiltradas.class); // por defecto: no filtrada
        servicio = new RecuperacionService(admins, enlaces, encoder, eventos,
                Clock.fixed(AHORA, ZoneOffset.UTC), filtradas, "https://festes-illes.pages.dev/");
        mikel = new AdminUsuario("mikel@ejemplo.com", "Mikel", "hash-viejo", AHORA.minusSeconds(86_400));
        org.springframework.test.util.ReflectionTestUtils.setField(mikel, "id", 1L);
    }

    @Test
    void unEmailSinCuentaNoHaceNadaVisible() {
        when(admins.findByEmailIgnoreCase("nadie@ejemplo.com")).thenReturn(Optional.empty());
        servicio.solicitar("nadie@ejemplo.com"); // no lanza nada: misma respuesta que si existiera
        verify(enlaces, never()).save(any());
        verify(eventos, never()).publishEvent(any(Object.class));
    }

    @Test
    void conCuentaGuardaSoloElHashYEnviaElEnlaceEnElFragmento() {
        when(admins.findByEmailIgnoreCase("mikel@ejemplo.com")).thenReturn(Optional.of(mikel));
        servicio.solicitar(" mikel@ejemplo.com ");

        ArgumentCaptor<Object> ev = ArgumentCaptor.forClass(Object.class);
        verify(eventos).publishEvent(ev.capture());
        String enlace = ((RecuperacionService.EnlaceSolicitado) ev.getValue()).enlace();
        assertThat(enlace).startsWith("https://festes-illes.pages.dev/admin/restablecer#");
        String token = enlace.substring(enlace.indexOf('#') + 1);
        assertThat(TokenInvitacion.formatoValido(token)).isTrue();

        ArgumentCaptor<RestablecimientoPassword> guardado = ArgumentCaptor.forClass(RestablecimientoPassword.class);
        verify(enlaces).save(guardado.capture());
        Object hash = org.springframework.test.util.ReflectionTestUtils.getField(guardado.getValue(), "tokenHash");
        assertThat(hash).isEqualTo(TokenInvitacion.hash(token)).isNotEqualTo(token);
        verify(enlaces).borrarDeAdmin(1L); // el enlace anterior deja de valer
    }

    @Test
    void unEnlaceMalFormadoOInexistenteSeRechaza() {
        assertThatThrownBy(() -> servicio.restablecer("basura", "una contraseña larga"))
                .isInstanceOf(PeticionInvalidaException.class).hasMessage("enlace_invalido");
        String token = TokenInvitacion.nuevo();
        when(enlaces.findByTokenHash(TokenInvitacion.hash(token))).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicio.restablecer(token, "una contraseña larga"))
                .isInstanceOf(PeticionInvalidaException.class).hasMessage("enlace_invalido");
    }

    @Test
    void unEnlaceCaducadoSeRechazaYSeBorra() {
        String token = TokenInvitacion.nuevo();
        RestablecimientoPassword viejo = new RestablecimientoPassword(1L, TokenInvitacion.hash(token), AHORA.minusSeconds(3600), AHORA.minusSeconds(1));
        when(enlaces.findByTokenHash(TokenInvitacion.hash(token))).thenReturn(Optional.of(viejo));
        assertThatThrownBy(() -> servicio.restablecer(token, "una contraseña larga"))
                .isInstanceOf(PeticionInvalidaException.class).hasMessage("enlace_caducado");
        verify(enlaces).delete(viejo);
    }

    @Test
    void conUnEnlaceValidoCambiaLaContraseñaCierraSesionesYAvisa() {
        String token = TokenInvitacion.nuevo();
        RestablecimientoPassword valido = new RestablecimientoPassword(1L, TokenInvitacion.hash(token), AHORA, AHORA.plusSeconds(600));
        when(enlaces.findByTokenHash(TokenInvitacion.hash(token))).thenReturn(Optional.of(valido));
        when(admins.findById(1L)).thenReturn(Optional.of(mikel));
        when(encoder.encode("una contraseña larga")).thenReturn("hash-nuevo");

        servicio.restablecer(token, "una contraseña larga");

        assertThat(mikel.getPasswordHash()).isEqualTo("hash-nuevo");
        assertThat(mikel.tokenVigente(AHORA.minusSeconds(60))).isFalse(); // las sesiones anteriores ya no valen
        verify(enlaces).borrarDeAdmin(1L); // un solo uso
        verify(eventos).publishEvent(any(RecuperacionService.PasswordRestablecida.class));
    }

    @Test
    void unaContraseñaFiltradaSeRechazaSinGastarElEnlace() {
        String token = TokenInvitacion.nuevo();
        RestablecimientoPassword valido = new RestablecimientoPassword(1L, TokenInvitacion.hash(token), AHORA, AHORA.plusSeconds(600));
        when(enlaces.findByTokenHash(TokenInvitacion.hash(token))).thenReturn(Optional.of(valido));
        when(filtradas.filtrada("password123456")).thenReturn(true);
        assertThatThrownBy(() -> servicio.restablecer(token, "password123456"))
                .isInstanceOf(PeticionInvalidaException.class).hasMessage("password_filtrada");
        verify(enlaces, never()).borrarDeAdmin(any());
    }

    @Test
    void unaContraseñaCortaNoGastaElEnlace() {
        String token = TokenInvitacion.nuevo();
        RestablecimientoPassword valido = new RestablecimientoPassword(1L, TokenInvitacion.hash(token), AHORA, AHORA.plusSeconds(600));
        when(enlaces.findByTokenHash(TokenInvitacion.hash(token))).thenReturn(Optional.of(valido));
        assertThatThrownBy(() -> servicio.restablecer(token, "corta"))
                .isInstanceOf(PeticionInvalidaException.class).hasMessage("password_demasiado_corta");
        verify(enlaces, never()).borrarDeAdmin(any());
    }
}
