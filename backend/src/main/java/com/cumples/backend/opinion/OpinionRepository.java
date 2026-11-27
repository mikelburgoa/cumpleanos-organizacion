package com.cumples.backend.opinion;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OpinionRepository extends JpaRepository<Opinion, Long> {

    Optional<Opinion> findByTokenHash(String tokenHash);

    List<Opinion> findByEstadoOrderByEnviadaEnDesc(EstadoOpinion estado, Limit limite);

    List<Opinion> findAllByOrderByInvitadaEnDesc();

    @Modifying
    @Query("delete from Opinion o where o.solicitudId = :solicitudId and o.estado = com.cumples.backend.opinion.EstadoOpinion.INVITADA")
    int borrarInvitacionesSinUsar(@Param("solicitudId") Long solicitudId);

    /** Invitaciones que nadie respondió y ya caducaron: solo guardan el nombre de la familia. */
    @Modifying
    @Query("delete from Opinion o where o.estado = com.cumples.backend.opinion.EstadoOpinion.INVITADA and o.expiraEn < :ahora")
    int borrarInvitacionesCaducadas(@Param("ahora") Instant ahora);

    /** Opiniones rechazadas (no se publicaron) que ya no hace falta guardar. */
    @Modifying
    @Query("delete from Opinion o where o.estado = com.cumples.backend.opinion.EstadoOpinion.RECHAZADA and o.invitadaEn < :antesDe")
    int borrarRechazadasAntiguas(@Param("antesDe") Instant antesDe);
}
