package com.cumples.backend.comun;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class ConfiguracionGeneral {

    /** Reloj en hora de Menorca. Inyectarlo (en vez de usar now()) permite probar con fechas fijas. */
    @Bean
    public Clock reloj() {
        return Clock.system(ZoneId.of("Europe/Madrid"));
    }
}
