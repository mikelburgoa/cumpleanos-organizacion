package com.cumples.backend.calendario;

import java.time.LocalDate;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FestivoImportadoRepository extends JpaRepository<FestivoImportado, LocalDate> { }
