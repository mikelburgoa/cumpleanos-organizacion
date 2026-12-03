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

    /** Fiestas confirmadas cuya fecha ya pasó (se dan por realizadas). */
    List<Solicitud> findByEstadoAndFechaEventoBefore(EstadoSolicitud estado, LocalDate antesDe);

    /** Fiestas realizadas recientes a las que aún no se ha pedido opinión ni se ha avisado. */
    @Query("""
            select s from Solicitud s
             where s.estado = com.cumples.backend.solicitud.EstadoSolicitud.REALIZADA
               and s.fechaEvento < :hoy and s.fechaEvento >= :desde
               and s.opinionPedidaEn is null and s.avisoOpinionEn is null
               and (s.email is not null or s.telefono is not null)
             order by s.fechaEvento
            """)
    List<Solicitud> pendientesDeAvisoOpinion(@Param("hoy") LocalDate hoy, @Param("desde") LocalDate desde);

    /**
     * Borra los datos personales de las solicitudes antiguas y deja solo lo necesario para
     * estadísticas (fecha, franja, estado). Afecta a las de fiestas ya pasadas hace tiempo y a las
     * descartadas que llevan un tiempo sin seguir adelante.
     */
    @Modifying
    @Query("""
            update Solicitud s
               set s.nombre = :anonimo, s.email = null, s.telefono = null, s.mensaje = null, s.notas = null
             where s.nombre <> :anonimo
               and (s.fechaEvento < :fiestaAntesDe
                    or (s.estado = com.cumples.backend.solicitud.EstadoSolicitud.DESCARTADA and s.creadaEn < :descartadaAntesDe))
            """)
    int anonimizarAntiguas(@Param("anonimo") String anonimo,
                           @Param("fiestaAntesDe") LocalDate fiestaAntesDe,
                           @Param("descartadaAntesDe") Instant descartadaAntesDe);

    java.util.Optional<Solicitud> findByReciboHash(String reciboHash);
}
