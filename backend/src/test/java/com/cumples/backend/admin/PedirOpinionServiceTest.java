package com.cumples.backend.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.cumples.backend.comun.ConflictoException;
import com.cumples.backend.comun.PeticionInvalidaException;
import com.cumples.backend.comun.ServicioNoDisponibleException;
import com.cumples.backend.opinion.OpinionService;
import com.cumples.backend.solicitud.EstadoSolicitud;
import com.cumples.backend.solicitud.Franja;
import com.cumples.backend.solicitud.Solicitud;
import com.cumples.backend.solicitud.SolicitudRepository;

class PedirOpinionServiceTest {

    private static final Instant AHORA = Instant.parse("2027-03-02T09:00:00Z");
    private static final String ENLACE = "https://festes-illes.pages.dev/opinion/abc";

    private SolicitudRepository solicitudes;
    private OpinionService opiniones;
    private MensajesOpinion mensajes;
    private PedirOpinionService servicio;

    @BeforeEach
    void preparar() {
        solicitudes = mock(SolicitudRepository.class);
        opiniones = mock(OpinionService.class);
        mensajes = mock(MensajesOpinion.class);
        AdminUsuarioRepository admins = mock(AdminUsuarioRepository.class);
        when(admins.findById(1L)).thenReturn(Optional.of(new AdminUsuario("mikel@ejemplo.com", "Mikel", "h", AHORA)));
        when(opiniones.invitar(anyString(), any(), anyString(), anyString()))
                .thenReturn(new OpinionService.Invitacion(5L, ENLACE, AHORA.plusSeconds(3600)));
        servicio = new PedirOpinionService(solicitudes, admins, opiniones, mensajes, Clock.fixed(AHORA, ZoneId.of("Europe/Madrid")));
    }

    private Solicitud solicitud(EstadoSolicitud estado, String email, String telefono, String idioma) {
        Solicitud s = new Solicitud(LocalDate.of(2027, 3, 1), Franja.TARDE, "Cumple", "Laura", email, telefono, idioma, AHORA);
        ReflectionTestUtils.setField(s, "id", 7L);
        s.cambiarEstado(estado);
        when(solicitudes.findById(7L)).thenReturn(Optional.of(s));
        return s;
    }

    @Test
    void soloSePideEnFiestasRealizadas() {
        solicitud(EstadoSolicitud.CONFIRMADA, "laura@ejemplo.com", null, "es");
        assertThatThrownBy(() -> servicio.pedir(7L, PedirOpinionService.Canal.EMAIL, "1"))
                .isInstanceOf(ConflictoException.class).hasMessage("solicitud_no_realizada");
    }

    @Test
    void sinEseContactoNoSePuedeUsarEseCanal() {
        solicitud(EstadoSolicitud.REALIZADA, null, "600111222", "es");
        assertThatThrownBy(() -> servicio.pedir(7L, PedirOpinionService.Canal.EMAIL, "1"))
                .isInstanceOf(PeticionInvalidaException.class).hasMessage("sin_email");
    }

    @Test
    void porEmailLoEnviaYNoDevuelveElEnlace() {
        Solicitud s = solicitud(EstadoSolicitud.REALIZADA, "laura@ejemplo.com", null, "ca");
        when(mensajes.enviarEmail(eq("laura@ejemplo.com"), eq("Laura"), eq("Mikel"), any(), eq("ca"), eq(ENLACE))).thenReturn(true);

        PedirOpinionService.Resultado r = servicio.pedir(7L, PedirOpinionService.Canal.EMAIL, "1");

        assertThat(r.whatsapp()).isNull();
        assertThat(r.opinionCanal()).isEqualTo("EMAIL");
        assertThat(s.getOpinionPedidaEn()).isEqualTo(AHORA);
        verify(opiniones).invitar("Laura", 7L, "ca", "1");
    }

    @Test
    void siElEmailNoSaleFallaYNoMarcaNada() {
        Solicitud s = solicitud(EstadoSolicitud.REALIZADA, "laura@ejemplo.com", null, "es");
        when(mensajes.enviarEmail(any(), any(), any(), any(), any(), any())).thenReturn(false);
        assertThatThrownBy(() -> servicio.pedir(7L, PedirOpinionService.Canal.EMAIL, "1"))
                .isInstanceOf(ServicioNoDisponibleException.class).hasMessage("email_no_enviado");
        assertThat(s.getOpinionPedidaEn()).isNull();
    }

    @Test
    void porWhatsappDevuelveElMensajePreparado() {
        solicitud(EstadoSolicitud.REALIZADA, null, "600 111 222", "es");
        PedirOpinionService.Resultado r = servicio.pedir(7L, PedirOpinionService.Canal.WHATSAPP, "1");
        assertThat(r.whatsapp()).startsWith("https://wa.me/34600111222?text=").contains("Hola%20Laura").doesNotContain("+");
        verify(mensajes, never()).enviarEmail(any(), any(), any(), any(), any(), any());
    }
}
