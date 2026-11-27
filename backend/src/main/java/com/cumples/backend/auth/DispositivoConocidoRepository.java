package com.cumples.backend.auth;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DispositivoConocidoRepository extends JpaRepository<DispositivoConocido, Long> {

    Optional<DispositivoConocido> findByAdminIdAndHash(Long adminId, String hash);
}
