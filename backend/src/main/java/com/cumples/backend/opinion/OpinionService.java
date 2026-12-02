package com.cumples.backend.opinion;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cumples.backend.comun.ConflictoException;
import com.cumples.backend.comun.NoEncontradoException;
import com.cumples.backend.comun.PeticionInvalidaException;

/**
 * Opiniones de familias, siempre por invitación:
 * <ol>
 *   <li>La organizadora crea la invitación: enlace de un solo uso, válido 30 días. En la base de datos solo va el hash del token.</li>
 *   <li>La familia abre el enlace y escribe su opinión, que queda PENDIENTE.</li>
 *   <li>La organizadora la aprueba (se publica en la web) o la rechaza.</li>
 * </ol>
 */
@Service
public class OpinionService {

    private static final Logger log = LoggerFactory.getLogger(OpinionService.class);
    static final Duration VALIDEZ_INVITACION = Duration.ofDays(30);

    private final OpinionRepository opiniones;
    private final Clock reloj;
    private final String urlWeb;

    public OpinionService(OpinionRepository opiniones, Clock reloj, @Value("${app.web.url-publica}") String urlWeb) {
        this.opiniones = opiniones;
        this.reloj = reloj;
        this.urlWeb = urlWeb.replaceAll("/+$", "");
    }

    /**
     * Crea la invitación de una solicitud y devuelve el enlace. El token en claro solo existe en esta
     * respuesta (en la base de datos va su hash). Si ya había una invitación sin usar, deja de valer.
     */
    @Transactional
    public Invitacion invitar(String nombre, Long solicitudId, String idioma, String adminId) {
        opiniones.borrarInvitacionesSinUsar(solicitudId);
        String token = TokenInvitacion.nuevo();
        Instant ahora = Instant.now(reloj);
        Opinion o = opiniones.save(new Opinion(TokenInvitacion.hash(token), solicitudId, nombre.strip(), ahora,
                ahora.plus(VALIDEZ_INVITACION)));
        log.info("Admin {} creó la invitación a opinión {} (solicitud {})", adminId, o.getId(), solicitudId);
        String ruta = "ca".equals(idioma) ? "/ca/opinio/" : "/opinion/";
        return new Invitacion(o.getId(), urlWeb + ruta + token, o.getExpiraEn());
    }

    @Transactional(readOnly = true)
    public List<OpinionAdminDto> listarTodas() {
        return opiniones.findAllByOrderByInvitadaEnDesc().stream().map(OpinionAdminDto::de).toList();
    }

    @Transactional
    public OpinionAdminDto moderar(Long id, EstadoOpinion nuevo, String adminId) {
        if (nuevo != EstadoOpinion.APROBADA && nuevo != EstadoOpinion.RECHAZADA && nuevo != EstadoOpinion.PENDIENTE) {
            throw new PeticionInvalidaException("estado_no_permitido");
        }
        Opinion o = opiniones.findById(id).orElseThrow(() -> new NoEncontradoException("opinion_no_encontrada"));
        if (o.getEstado() == EstadoOpinion.INVITADA) throw new ConflictoException("opinion_sin_respuesta");
        o.moderar(nuevo);
        log.info("Admin {} marcó la opinión {} como {}", adminId, id, nuevo);
        return OpinionAdminDto.de(o);
    }

    @Transactional
    public void eliminar(Long id, String adminId) {
        if (!opiniones.existsById(id)) throw new NoEncontradoException("opinion_no_encontrada");
        opiniones.deleteById(id);
        log.info("Admin {} eliminó la opinión {}", adminId, id);
    }

    @Transactional(readOnly = true)
    public String nombreInvitado(String token) {
        return invitacionValida(token).getNombreInvitado();
    }

    @Transactional
    public void responder(String token, String autor, String texto, int estrellas, String idioma) {
        Opinion o = invitacionValida(token);
        o.responder(autor.strip(), texto.strip(), estrellas, idioma == null ? "es" : idioma, Instant.now(reloj));
        log.info("Recibida respuesta a la invitación {}", o.getId());
    }

    @Transactional(readOnly = true)
    public List<OpinionPublicaDto> aprobadas() {
        return opiniones.findByEstadoOrderByEnviadaEnDesc(EstadoOpinion.APROBADA, Limit.of(20))
                .stream().map(OpinionPublicaDto::de).toList();
    }

    /** Mismo error si el token no existe, ya se usó o caducó: no damos pistas. */
    private Opinion invitacionValida(String token) {
        if (!TokenInvitacion.formatoValido(token)) throw new NoEncontradoException("invitacion_no_valida");
        return opiniones.findByTokenHash(TokenInvitacion.hash(token))
                .filter(o -> o.admiteRespuesta(Instant.now(reloj)))
                .orElseThrow(() -> new NoEncontradoException("invitacion_no_valida"));
    }

    public record Invitacion(Long id, String enlace, Instant expiraEn) { }

    public record OpinionAdminDto(Long id, Long solicitudId, String nombreInvitado, EstadoOpinion estado, String autor,
                                  String texto, Integer estrellas, String idioma, Instant invitadaEn, Instant expiraEn,
                                  Instant enviadaEn) {
        static OpinionAdminDto de(Opinion o) {
            return new OpinionAdminDto(o.getId(), o.getSolicitudId(), o.getNombreInvitado(), o.getEstado(), o.getAutor(),
                    o.getTexto(), o.getEstrellas(), o.getIdioma(), o.getInvitadaEn(), o.getExpiraEn(), o.getEnviadaEn());
        }
    }

    /** Lo que se publica: sin ids ni nombres internos. */
    public record OpinionPublicaDto(String autor, String texto, int estrellas, String idioma) {
        static OpinionPublicaDto de(Opinion o) {
            return new OpinionPublicaDto(o.getAutor(), o.getTexto(), o.getEstrellas(), o.getIdioma());
        }
    }
}
