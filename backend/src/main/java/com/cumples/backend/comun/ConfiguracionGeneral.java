package com.cumples.backend.comun;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Activa las tareas programadas y el trabajo en segundo plano (@Async), y define el reloj de la aplicación. */
@Configuration
@EnableScheduling
@EnableAsync
public class ConfiguracionGeneral {

    /** Reloj en hora de Menorca. Inyectarlo (en vez de usar now()) permite probar con fechas fijas. */
    @Bean
    public Clock reloj() {
        return Clock.system(ZoneId.of("Europe/Madrid"));
    }
}
