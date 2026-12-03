package com.cumples.backend.tiemporeal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyEmitter.DataWithMediaType;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

class CanalPanelTest {

    /** Emisor de prueba: apunta lo que se le envía, o falla como un panel que ya se cerró. */
    static class EmisorFalso extends SseEmitter {
        final List<Set<DataWithMediaType>> enviados = new ArrayList<>();
        boolean roto;
        boolean cerrado;

        @Override
        public void send(SseEventBuilder evento) throws IOException {
            if (roto) throw new IOException("conexión cerrada");
            enviados.add(evento.build());
        }

        @Override
        public void complete() { cerrado = true; }

        String texto() {
            return enviados.stream().flatMap(Set::stream).map(d -> String.valueOf(d.getData())).collect(Collectors.joining());
        }
    }

    private final List<EmisorFalso> creados = new ArrayList<>();
    private final CanalPanel canal = new CanalPanel(() -> { EmisorFalso e = new EmisorFalso(); creados.add(e); return e; });

    @Test
    void alConectarseRecibeUnSaludo() {
        canal.suscribir();
        assertThat(canal.conexionesAbiertas()).isEqualTo(1);
        assertThat(creados.get(0).texto()).contains("conectado");
    }

    @Test
    void unaSolicitudNuevaAvisaATodosLosPanelesSinDatosPersonales() {
        canal.suscribir();
        canal.suscribir();
        canal.alCrearSolicitud(new com.cumples.backend.solicitud.SolicitudCreadaEvent(1L, null, null,
                "Laura", "laura@ejemplo.com", "600000000", "es", "Hola", null, null, null));

        for (EmisorFalso e : creados) {
            assertThat(e.texto()).contains("solicitud");
            assertThat(e.texto()).doesNotContain("Laura").doesNotContain("laura@ejemplo.com").doesNotContain("600000000");
        }
    }

    @Test
    void unPanelCerradoSeOlvidaSinRomperALosDemas() {
        canal.suscribir();
        canal.suscribir();
        creados.get(0).roto = true;

        assertThatCode(() -> canal.difundir("solicitud")).doesNotThrowAnyException();
        assertThat(canal.conexionesAbiertas()).isEqualTo(1);
        assertThat(creados.get(1).texto()).contains("solicitud");
    }

    @Test
    void elLatidoMantieneLaConexion() {
        canal.suscribir();
        canal.latido();
        assertThat(creados.get(0).texto()).contains("latido");
    }

    @Test
    void nuncaHayMasDeVeinteConexiones() {
        for (int i = 0; i < CanalPanel.MAX_CONEXIONES + 3; i++) canal.suscribir();
        assertThat(canal.conexionesAbiertas()).isEqualTo(CanalPanel.MAX_CONEXIONES);
        assertThat(creados.get(0).cerrado).isTrue(); // se cierran las más antiguas
        assertThat(creados.get(creados.size() - 1).cerrado).isFalse();
    }
}
