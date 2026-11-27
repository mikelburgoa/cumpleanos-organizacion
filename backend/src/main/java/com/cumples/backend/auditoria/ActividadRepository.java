package com.cumples.backend.auditoria;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ActividadRepository extends JpaRepository<Actividad, Long> {

    List<Actividad> findAllByOrderByMomentoDesc(Limit limite);

    @Modifying
    @Query("delete from Actividad a where a.momento < :antesDe")
    int borrarAnterioresA(@Param("antesDe") Instant antesDe);
}
