package com.cumples.backend.solicitud;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SolicitudRepository extends JpaRepository<Solicitud, Long> {

    List<Solicitud> findByEstadoOrderByFechaEventoAscCreadaEnAsc(EstadoSolicitud estado);

    List<Solicitud> findAllByOrderByFechaEventoAscCreadaEnAsc();

    long countByEstado(EstadoSolicitud estado);
}
