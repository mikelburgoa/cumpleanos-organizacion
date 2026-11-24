package com.cumples.backend.admin;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminUsuarioRepository extends JpaRepository<AdminUsuario, Long> {

    Optional<AdminUsuario> findByEmailIgnoreCase(String email);
}
