package com.cumples.backend.controller;

import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final JdbcTemplate jdbc;

    public HealthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Comprueba que el backend está vivo y que llega a la base de datos de Neon
    @GetMapping("/health")
    public Map<String, String> health() {
        String db;
        try {
            jdbc.queryForObject("SELECT 1", Integer.class);
            db = "ok";
        } catch (Exception e) {
            db = "error";
        }
        return Map.of("status", "ok", "database", db);
    }
}
