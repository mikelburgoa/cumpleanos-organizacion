package com.cumples.backend.admin;

import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cumples.backend.calendario.DiaBloqueado;
import com.cumples.backend.calendario.DiaBloqueadoRepository;
import com.cumples.backend.calendario.DisponibilidadService;
import com.cumples.backend.comun.ConflictoException;
import com.cumples.backend.comun.NoEncontradoException;
import com.cumples.backend.comun.PeticionInvalidaException;

/**
 * Bloqueos manuales del calendario (vacaciones, otros compromisos). Los días ocupados por una
 * fiesta no se tocan aquí: se liberan cambiando el estado de su solicitud.
 */
@Service
public class GestionDiasService {

    private static final Logger log = LoggerFactory.getLogger(GestionDiasService.class);

    private final DiaBloqueadoRepository dias;
    private final DisponibilidadService disponibilidad;

    public GestionDiasService(DiaBloqueadoRepository dias, DisponibilidadService disponibilidad) {
        this.dias = dias;
        this.disponibilidad = disponibilidad;
    }

    @Transactional(readOnly = true)
    public List<DiaDto> listar(LocalDate desde, LocalDate hasta) {
        if (hasta.isBefore(desde) || desde.plusYears(2).isBefore(hasta)) {
            throw new PeticionInvalidaException("rango_invalido");
        }
        return dias.findByFechaBetweenOrderByFecha(desde, hasta).stream().map(DiaDto::de).toList();
    }

    @Transactional
    public DiaDto bloquear(LocalDate fecha, String motivo, String adminId) {
        if (fecha.isBefore(disponibilidad.hoy())) throw new PeticionInvalidaException("fecha_pasada");
        if (dias.existsById(fecha)) throw new ConflictoException("dia_ya_bloqueado");
        DiaBloqueado d = dias.save(new DiaBloqueado(fecha, motivo == null || motivo.isBlank() ? null : motivo.strip(), null));
        log.info("Admin {} bloqueó el día {}", adminId, fecha);
        return DiaDto.de(d);
    }

    /** Solo se liberan a mano los bloqueos manuales; los de una fiesta se liberan cambiando su estado. */
    @Transactional
    public void desbloquear(LocalDate fecha, String adminId) {
        DiaBloqueado d = dias.findById(fecha).orElseThrow(() -> new NoEncontradoException("dia_no_bloqueado"));
        if (d.getSolicitudId() != null) throw new ConflictoException("dia_de_fiesta_confirmada");
        dias.delete(d);
        log.info("Admin {} desbloqueó el día {}", adminId, fecha);
    }

    public record DiaDto(LocalDate fecha, String motivo, Long solicitudId) {
        static DiaDto de(DiaBloqueado d) {
            return new DiaDto(d.getFecha(), d.getMotivo(), d.getSolicitudId());
        }
    }
}
