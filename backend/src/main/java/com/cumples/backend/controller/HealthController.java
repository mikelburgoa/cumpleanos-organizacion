package com.cumples.backend.controller;

import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Estado del servicio: /api/ping no toca la base de datos; /api/health sí. */
@RestController
@RequestMapping("/api")
public class HealthController {

    private final JdbcTemplate jdbc;

    public HealthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Para el monitor externo (UptimeRobot): mantiene despierto el backend en Render y avisa si
     * se cae. NO toca la base de datos a propósito: si la consultáramos cada 5 minutos, Neon no
     * podría "dormirse" nunca y gastaríamos las horas de cómputo del plan gratis.
     */
    @GetMapping("/ping")
    public Map<String, String> ping() {
        return Map.of("status", "ok");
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
