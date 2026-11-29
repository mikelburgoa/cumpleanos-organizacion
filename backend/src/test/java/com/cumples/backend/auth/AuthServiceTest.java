package com.cumples.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.cumples.backend.admin.AdminUsuario;
import com.cumples.backend.admin.AdminUsuarioRepository;
import com.cumples.backend.opinion.TokenInvitacion;

/** Hallazgo de la revisión de seguridad: cualquiera podía bloquear la cuenta y dejar fuera a la administradora. */
class AuthServiceTest {

    private static final Instant AHORA = Instant.parse("2027-01-10T10:00:00Z");
    private static final String PASSWORD = "faro-sandia-lunes-27";

    private AdminUsuarioRepository admins;
    private DispositivoConocidoRepository conocidos;
    private AuthService auth;
    private AdminUsuario mikel;

    @BeforeEach
    void preparar() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4); // coste bajo: el test va rápido
        admins = mock(AdminUsuarioRepository.class);
        conocidos = mock(DispositivoConocidoRepository.class);
        JwtEncoder jwt = mock(JwtEncoder.class);
        when(jwt.encode(any())).thenReturn(Jwt.withTokenValue("token").header("alg", "HS256").claim("sub", "1").build());
        auth = new AuthService(admins, encoder, jwt, Clock.fixed(AHORA, ZoneOffset.UTC),
                mock(ContrasenasFiltradas.class), conocidos, 8);

        mikel = new AdminUsuario("mikel@ejemplo.com", "Mikel", encoder.encode(PASSWORD), AHORA.minusSeconds(86_400));
        ReflectionTestUtils.setField(mikel, "id", 1L);
        when(admins.findByEmailIgnoreCase("mikel@ejemplo.com")).thenReturn(Optional.of(mikel));
        when(conocidos.findByAdminIdAndHash(anyLong(), anyString())).thenReturn(Optional.empty());
        for (int i = 0; i < 5; i++) mikel.registrarFallo(AHORA); // un atacante la bloquea
    }

    @Test
    void bloqueadaNiConLaContrasenaCorrectaDesdeUnNavegadorDesconocido() {
        assertThat(mikel.estaBloqueado(AHORA)).isTrue();
        assertThatThrownBy(() -> auth.login("mikel@ejemplo.com", PASSWORD, "id-del-atacante"))
                .isInstanceOf(CredencialesInvalidasException.class);
        assertThatThrownBy(() -> auth.login("mikel@ejemplo.com", PASSWORD, null))
                .isInstanceOf(CredencialesInvalidasException.class);
    }

    @Test
    void desdeSuNavegadorConocidoLaAdministradoraEntraAunqueEsteBloqueada() {
        DispositivoConocido suyo = new DispositivoConocido(1L, "x", "Chrome en Windows", AHORA);
        when(conocidos.findByAdminIdAndHash(1L, TokenInvitacion.hash("id-de-mikel"))).thenReturn(Optional.of(suyo));
        AuthService.Acceso acceso = auth.login("mikel@ejemplo.com", PASSWORD, "id-de-mikel");
        assertThat(acceso.adminId()).isEqualTo(1L);
        assertThat(mikel.estaBloqueado(AHORA)).isFalse(); // y el acceso correcto la desbloquea
    }

    @Test
    void desdeSuNavegadorConocidoUnaContrasenaMalaSigueFallando() {
        DispositivoConocido suyo = new DispositivoConocido(1L, "x", "Chrome en Windows", AHORA);
        when(conocidos.findByAdminIdAndHash(1L, TokenInvitacion.hash("id-de-mikel"))).thenReturn(Optional.of(suyo));
        assertThatThrownBy(() -> auth.login("mikel@ejemplo.com", "otra-contrasena-cualquiera", "id-de-mikel"))
                .isInstanceOf(CredencialesInvalidasException.class);
    }
}
