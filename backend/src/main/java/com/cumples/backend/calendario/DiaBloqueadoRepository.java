package com.cumples.backend.calendario;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DiaBloqueadoRepository extends JpaRepository<DiaBloqueado, LocalDate> {

    List<DiaBloqueado> findByFechaBetweenOrderByFecha(LocalDate desde, LocalDate hasta);

    void deleteBySolicitudId(Long solicitudId);
}
