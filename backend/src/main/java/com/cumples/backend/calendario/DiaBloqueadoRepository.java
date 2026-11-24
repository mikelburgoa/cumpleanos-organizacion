package com.cumples.backend.calendario;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DiaBloqueadoRepository extends JpaRepository<DiaBloqueado, LocalDate> {

    List<DiaBloqueado> findByFechaBetweenOrderByFecha(LocalDate desde, LocalDate hasta);

    void deleteBySolicitudId(Long solicitudId);

    /** Días bloqueados ya muy pasados (el motivo puede llevar nombres escritos a mano). */
    @Modifying
    @Query("delete from DiaBloqueado d where d.fecha < :antesDe")
    int borrarAnterioresA(@Param("antesDe") LocalDate antesDe);
}
