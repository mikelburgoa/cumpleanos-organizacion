package com.cumples.backend.contenido;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PreguntaFrecuenteRepository extends JpaRepository<PreguntaFrecuente, Long> {

    List<PreguntaFrecuente> findAllByOrderByOrden();

    @Modifying
    @Query("delete from PreguntaFrecuente p")
    void borrarTodas();
}
