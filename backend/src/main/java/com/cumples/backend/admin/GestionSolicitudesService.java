package com.cumples.backend.admin;

import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cumples.backend.calendario.DiaBloqueado;
import com.cumples.backend.calendario.DiaBloqueadoRepository;
import com.cumples.backend.comun.ConflictoException;
import com.cumples.backend.comun.NoEncontradoException;
import com.cumples.backend.solicitud.EstadoSolicitud;
import com.cumples.backend.solicitud.Franja;
import com.cumples.backend.solicitud.Solicitud;
import com.cumples.backend.solicitud.SolicitudesCambiadasEvent;
import com.cumples.backend.solicitud.SolicitudRepository;

/**
 * Solicitudes en el panel: listar, contar por estado, cambiar estado, guardar notas y borrar.
 * El estado decide el calendario: CONFIRMADA y REALIZADA ocupan el día; el resto lo deja libre.
 */
@Service
public class GestionSolicitudesService {

    private static final Logger log = LoggerFactory.getLogger(GestionSolicitudesService.class);

    private final SolicitudRepository solicitudes;
    private final DiaBloqueadoRepository dias;
    private final org.springframework.context.ApplicationEventPublisher eventos;

    public GestionSolicitudesService(SolicitudRepository solicitudes, DiaBloqueadoRepository dias,
                                     org.springframework.context.ApplicationEventPublisher eventos) {
        this.eventos = eventos;
        this.solicitudes = solicitudes;
        this.dias = dias;
    }

    @Transactional(readOnly = true)
    public List<SolicitudDto> listar(EstadoSolicitud estado) {
        List<Solicitud> lista = estado == null
                ? solicitudes.findAllByOrderByFechaEventoAscCreadaEnAsc()
                : solicitudes.findByEstadoOrderByFechaEventoAscCreadaEnAsc(estado);
        return lista.stream().map(SolicitudDto::de).toList();
    }

    @Transactional(readOnly = true)
    public Map<EstadoSolicitud, Long> contar() {
        Map<EstadoSolicitud, Long> total = new EnumMap<>(EstadoSolicitud.class);
        for (EstadoSolicitud e : EstadoSolicitud.values()) total.put(e, solicitudes.countByEstado(e));
        return total;
    }

    /** Estados en los que la fiesta ocupa el día en el calendario público. */
    private static boolean ocupaDia(EstadoSolicitud e) {
        return e == EstadoSolicitud.CONFIRMADA || e == EstadoSolicitud.REALIZADA;
    }

    /**
     * Cambia el estado. Si pasa a CONFIRMADA o REALIZADA, el día se bloquea en el calendario
     * público; si vuelve a NUEVA, CONTACTADA o DESCARTADA, se libera.
     */
    @Transactional
    public SolicitudDto cambiarEstado(Long id, EstadoSolicitud nuevo, String adminId) {
        Solicitud s = solicitudes.findById(id).orElseThrow(() -> new NoEncontradoException("solicitud_no_encontrada"));
        EstadoSolicitud anterior = s.getEstado();
        if (anterior == nuevo) return SolicitudDto.de(s);

        if (ocupaDia(nuevo) && !ocupaDia(anterior)) {
            dias.findById(s.getFechaEvento()).ifPresent(d -> {
                if (!id.equals(d.getSolicitudId())) throw new ConflictoException("dia_ocupado");
            });
            if (!dias.existsById(s.getFechaEvento())) {
                dias.save(new DiaBloqueado(s.getFechaEvento(), "Fiesta confirmada", id));
            }
        } else if (!ocupaDia(nuevo) && ocupaDia(anterior)) {
            dias.deleteBySolicitudId(id);
        }

        s.cambiarEstado(nuevo);
        eventos.publishEvent(new SolicitudesCambiadasEvent()); // la familia ve en directo si su día sigue «pendiente»
        log.info("Admin {} cambió la solicitud {} de {} a {}", adminId, id, anterior, nuevo);
        return SolicitudDto.de(s);
    }

    @Transactional
    public SolicitudDto cambiarNotas(Long id, String notas, String adminId) {
        Solicitud s = solicitudes.findById(id).orElseThrow(() -> new NoEncontradoException("solicitud_no_encontrada"));
        s.cambiarNotas(notas);
        log.info("Admin {} actualizó las notas de la solicitud {}", adminId, id);
        return SolicitudDto.de(s);
    }

    /** Derecho de supresión (RGPD): borra la solicitud y sus datos personales. */
    @Transactional
    public void eliminar(Long id, String adminId) {
        if (!solicitudes.existsById(id)) throw new NoEncontradoException("solicitud_no_encontrada");
        dias.deleteBySolicitudId(id); // si estaba confirmada, su día queda libre en la web
        solicitudes.deleteById(id);
        eventos.publishEvent(new SolicitudesCambiadasEvent());
        log.info("Admin {} eliminó la solicitud {}", adminId, id);
    }

    public record SolicitudDto(Long id, LocalDate fecha, Franja franja, String mensaje, String nombre,
                               String email, String telefono, String idioma, EstadoSolicitud estado, Instant creadaEn,
                               Instant opinionPedidaEn, String opinionCanal, String notas,
                               Integer ninos, String servicios, Integer precioAproximado) {
        static SolicitudDto de(Solicitud s) {
            return new SolicitudDto(s.getId(), s.getFechaEvento(), s.getFranja(), s.getMensaje(), s.getNombre(),
                    s.getEmail(), s.getTelefono(), s.getIdioma(), s.getEstado(), s.getCreadaEn(),
                    s.getOpinionPedidaEn(), s.getOpinionCanal(), s.getNotas(),
                    s.getNinos(), s.getServicios(), s.getPrecioAproximado());
        }
    }
}
