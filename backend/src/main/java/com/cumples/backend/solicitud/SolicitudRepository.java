package com.cumples.backend.solicitud;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SolicitudRepository extends JpaRepository<Solicitud, Long> {

    List<Solicitud> findByEstadoOrderByFechaEventoAscCreadaEnAsc(EstadoSolicitud estado);

    List<Solicitud> findAllByOrderByFechaEventoAscCreadaEnAsc();

    long countByEstado(EstadoSolicitud estado);

    /**
     * Borra los datos personales de las solicitudes antiguas y deja solo lo necesario para
     * estadísticas (fecha, franja, estado). Afecta a las de fiestas ya pasadas hace tiempo y a las
     * descartadas que llevan un tiempo sin seguir adelante.
     */
    @Modifying
    @Query("""
            update Solicitud s
               set s.nombre = :anonimo, s.email = null, s.telefono = null, s.mensaje = null
             where s.nombre <> :anonimo
               and (s.fechaEvento < :fiestaAntesDe
                    or (s.estado = com.cumples.backend.solicitud.EstadoSolicitud.DESCARTADA and s.creadaEn < :descartadaAntesDe))
            """)
    int anonimizarAntiguas(@Param("anonimo") String anonimo,
                           @Param("fiestaAntesDe") LocalDate fiestaAntesDe,
                           @Param("descartadaAntesDe") Instant descartadaAntesDe);
}
