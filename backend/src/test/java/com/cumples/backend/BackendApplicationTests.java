package com.cumples.backend;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Arranca la aplicación completa: necesita la base de datos y las variables de entorno.
 * Desactivado para que la integración continua (sin base de datos) funcione.
 * Para lanzarlo en local, quita @Disabled.
 */
@Disabled("Necesita base de datos real")
@SpringBootTest
class BackendApplicationTests {

    @Test
    void contextLoads() {
    }
}
