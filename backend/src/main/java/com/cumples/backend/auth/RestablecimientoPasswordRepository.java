package com.cumples.backend.auth;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RestablecimientoPasswordRepository extends JpaRepository<RestablecimientoPassword, Long> {

    Optional<RestablecimientoPassword> findByTokenHash(String tokenHash);

    @Modifying
    @Query("delete from RestablecimientoPassword r where r.adminId = :adminId")
    int borrarDeAdmin(@Param("adminId") Long adminId);

    @Modifying
    @Query("delete from RestablecimientoPassword r where r.expiraEn < :ahora")
    int borrarCaducados(@Param("ahora") Instant ahora);
}
