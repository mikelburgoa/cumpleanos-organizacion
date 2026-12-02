package com.cumples.backend.seguridad;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EntradaDenegadaTest {

    @Test
    void tokenCaducadoEsNormal() {
        assertThat(EntradaDenegada.clasificar("/api/admin/solicitudes", true,
                "An error occurred while attempting to decode the Jwt: Jwt expired at 2027-01-10T10:00:00Z"))
                .isEqualTo(TipoEvento.TOKEN_CADUCADO);
    }

    @Test
    void tokenConFirmaFalsaEsSospechoso() {
        assertThat(EntradaDenegada.clasificar("/api/admin/solicitudes", true, "Failed to validate the token"))
                .isEqualTo(TipoEvento.TOKEN_FALSO);
        assertThat(EntradaDenegada.clasificar("/api/admin/solicitudes", true, null)).isEqualTo(TipoEvento.TOKEN_FALSO);
    }

    @Test
    void sinTokenEsUnaRutaNoPermitida() {
        assertThat(EntradaDenegada.clasificar("/wp-admin", false, "Full authentication is required"))
                .isEqualTo(TipoEvento.RUTA_NO_PERMITIDA);
        assertThat(EntradaDenegada.clasificar("/api/admin/solicitudes", false, null)).isEqualTo(TipoEvento.RUTA_NO_PERMITIDA);
    }
}
