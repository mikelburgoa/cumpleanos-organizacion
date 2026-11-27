package com.cumples.backend.contenido;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface TarifaExtraRepository extends JpaRepository<TarifaExtra, Long> {

    List<TarifaExtra> findAllByOrderByOrden();

    @Modifying
    @Query("delete from TarifaExtra e")
    void borrarTodos();
}
