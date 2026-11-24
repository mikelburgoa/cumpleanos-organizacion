package com.cumples.backend.solicitud;

import java.time.Clock;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cumples.backend.calendario.DisponibilidadService;
import com.cumples.backend.comun.ConflictoException;
import com.cumples.backend.comun.PeticionInvalidaException;

@Service
public class SolicitudService {

    private static final Logger log = LoggerFactory.getLogger(SolicitudService.class);

    private final SolicitudRepository solicitudes;
    private final DisponibilidadService disponibilidad;
    private final Clock reloj;

    public SolicitudService(SolicitudRepository solicitudes, DisponibilidadService disponibilidad, Clock reloj) {
        this.solicitudes = solicitudes;
        this.disponibilidad = disponibilidad;
        this.reloj = reloj;
    }

    @Transactional
    public void crear(NuevaSolicitudRequest r) {
        if (r.esBot()) {
            // Al bot le respondemos como si todo fuera bien, pero no guardamos nada
            log.info("Solicitud descartada por el campo trampa");
            return;
        }
        if (!disponibilidad.mesPermitido(java.time.YearMonth.from(r.fecha()))) {
            throw new PeticionInvalidaException("fecha_fuera_de_rango");
        }
        if (!disponibilidad.estaLibre(r.fecha())) {
            throw new ConflictoException("dia_ocupado");
        }
        solicitudes.save(new Solicitud(
                r.fecha(),
                r.franja(),
                limpiar(r.mensaje()),
                limpiar(r.nombre()),
                limpiar(r.email()),
                limpiar(r.telefono()),
                r.idioma() == null ? "es" : r.idioma(),
                Instant.now(reloj)));
        // No registramos datos personales en los logs (RGPD)
        log.info("Nueva solicitud para el {}", r.fecha());
    }

    private static String limpiar(String s) {
        if (s == null) return null;
        String t = s.strip();
        return t.isEmpty() ? null : t;
    }
}
