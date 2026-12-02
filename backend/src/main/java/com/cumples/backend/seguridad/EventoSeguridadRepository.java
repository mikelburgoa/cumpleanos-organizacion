package com.cumples.backend.seguridad;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventoSeguridadRepository extends JpaRepository<EventoSeguridad, Long> {

    List<EventoSeguridad> findByUltimaGreaterThanEqualOrderByUltimaDesc(Instant desde, Limit limite);

    /** Total de veces por tipo desde una fecha: cada fila es [TipoEvento, Long]. */
    @Query("select e.tipo, sum(e.veces) from EventoSeguridad e where e.ultima >= :desde group by e.tipo")
    List<Object[]> contarPorTipo(@Param("desde") Instant desde);

    @Modifying
    @Query("delete from EventoSeguridad e where e.ultima < :antesDe")
    int borrarAnterioresA(@Param("antesDe") Instant antesDe);
}
