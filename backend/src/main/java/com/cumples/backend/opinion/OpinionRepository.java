package com.cumples.backend.opinion;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OpinionRepository extends JpaRepository<Opinion, Long> {

    Optional<Opinion> findByTokenHash(String tokenHash);

    List<Opinion> findByEstadoOrderByEnviadaEnDesc(EstadoOpinion estado, Limit limite);

    List<Opinion> findAllByOrderByInvitadaEnDesc();
}
