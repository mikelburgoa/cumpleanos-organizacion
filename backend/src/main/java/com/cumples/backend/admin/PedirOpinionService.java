package com.cumples.backend.admin;

import java.time.Clock;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cumples.backend.comun.ConflictoException;
import com.cumples.backend.comun.NoEncontradoException;
import com.cumples.backend.comun.PeticionInvalidaException;
import com.cumples.backend.comun.ServicioNoDisponibleException;
import com.cumples.backend.opinion.OpinionService;
import com.cumples.backend.solicitud.EstadoSolicitud;
import com.cumples.backend.solicitud.Solicitud;
import com.cumples.backend.solicitud.SolicitudRepository;

/**
 * "Pedir opinión" desde una solicitud realizada: crea la invitación y la manda por el canal que usó
 * la familia. El enlace nunca se muestra en el panel.
 * <ul>
 *   <li>EMAIL: se envía desde el servidor. Si el email no sale, no se guarda nada (rollback).</li>
 *   <li>WHATSAPP: se devuelve el enlace de WhatsApp con el mensaje escrito; la organizadora solo pulsa enviar.</li>
 * </ul>
 * Volver a pedirla anula el enlace anterior que no se haya usado.
 */
@Service
public class PedirOpinionService {

    public enum Canal { EMAIL, WHATSAPP }

    public record Resultado(Instant opinionPedidaEn, String opinionCanal, String whatsapp) { }

    private static final Logger log = LoggerFactory.getLogger(PedirOpinionService.class);

    private final SolicitudRepository solicitudes;
    private final AdminUsuarioRepository admins;
    private final OpinionService opiniones;
    private final MensajesOpinion mensajes;
    private final Clock reloj;

    public PedirOpinionService(SolicitudRepository solicitudes, AdminUsuarioRepository admins, OpinionService opiniones,
                               MensajesOpinion mensajes, Clock reloj) {
        this.solicitudes = solicitudes;
        this.admins = admins;
        this.opiniones = opiniones;
        this.mensajes = mensajes;
        this.reloj = reloj;
    }

    @Transactional
    public Resultado pedir(Long solicitudId, Canal canal, String adminId) {
        Solicitud s = solicitudes.findById(solicitudId).orElseThrow(() -> new NoEncontradoException("solicitud_no_encontrada"));
        if (s.getEstado() != EstadoSolicitud.REALIZADA) throw new ConflictoException("solicitud_no_realizada");
        if (canal == Canal.EMAIL && s.getEmail() == null) throw new PeticionInvalidaException("sin_email");
        if (canal == Canal.WHATSAPP && s.getTelefono() == null) throw new PeticionInvalidaException("sin_telefono");

        String firma = admins.findById(Long.valueOf(adminId)).map(AdminUsuario::getNombre).orElse("Festes Illes");
        String enlace = opiniones.invitar(s.getNombre(), s.getId(), s.getIdioma(), adminId).enlace();

        String whatsapp = null;
        if (canal == Canal.EMAIL) {
            if (!mensajes.enviarEmail(s.getEmail(), s.getNombre(), firma, s.getFechaEvento(), s.getIdioma(), enlace)) {
                throw new ServicioNoDisponibleException("email_no_enviado"); // deshace la invitación
            }
        } else {
            whatsapp = MensajesOpinion.enlaceWhatsapp(s.getTelefono(), s.getNombre(), firma, s.getIdioma(), enlace);
        }
        s.marcarOpinionPedida(canal.name(), Instant.now(reloj));
        log.info("Admin {} pidió opinión a la solicitud {} por {}", adminId, solicitudId, canal);
        return new Resultado(s.getOpinionPedidaEn(), s.getOpinionCanal(), whatsapp);
    }
}
