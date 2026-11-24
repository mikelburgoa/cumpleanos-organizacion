package com.cumples.backend.foto;

import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface FotoRepository extends JpaRepository<Foto, Long> {

    List<Foto> findByVisibleTrueOrderByOrdenAscCreadaEnDesc(Limit limite);

    List<Foto> findAllByOrderByOrdenAscCreadaEnDesc();

    @Query("select coalesce(max(f.orden), 0) from Foto f")
    int ordenMaximo();
}
