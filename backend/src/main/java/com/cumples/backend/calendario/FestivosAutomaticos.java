package com.cumples.backend.calendario;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.cumples.backend.comun.ServicioNoDisponibleException;

/**
 * Bloquea solos los festivos oficiales (nacionales y de Baleares) de este año y el siguiente,
 * con su nombre como motivo: en la web salen como no disponibles sin que la organizadora haga nada.
 * <p>
 * Cada festivo se bloquea UNA vez: si después lo libera en el panel (quiere trabajar ese día),
 * no se vuelve a bloquear. Si el día ya estaba ocupado (por ejemplo, una fiesta confirmada), no se toca.
 * Se ejecuta poco después de arrancar y luego cada 12 horas; si la API de festivos no responde,
 * lo intenta en la siguiente vuelta.
 */
@Component
public class FestivosAutomaticos {

    private static final Logger log = LoggerFactory.getLogger(FestivosAutomaticos.class);

    private final FestivosService festivos;
    private final FestivoImportadoRepository importados;
    private final DiaBloqueadoRepository dias;
    private final Clock reloj;
    private final boolean activo;

    public FestivosAutomaticos(FestivosService festivos, FestivoImportadoRepository importados, DiaBloqueadoRepository dias,
                               Clock reloj, @Value("${app.festivos.bloquear-automaticamente:true}") boolean activo) {
        this.festivos = festivos;
        this.importados = importados;
        this.dias = dias;
        this.reloj = reloj;
        this.activo = activo;
    }

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT12H")
    public int ejecutar() {
        if (!activo) return 0;
        LocalDate hoy = LocalDate.now(reloj);
        Instant ahora = Instant.now(reloj);
        int bloqueados = 0;
        for (int anio = hoy.getYear(); anio <= hoy.getYear() + 1; anio++) {
            try {
                for (FestivosService.Festivo f : festivos.de(anio)) {
                    if (f.fecha().isBefore(hoy) || importados.existsById(f.fecha())) continue;
                    if (!dias.existsById(f.fecha())) {
                        dias.save(new DiaBloqueado(f.fecha(), f.nombre(), null));
                        bloqueados++;
                    }
                    importados.save(new FestivoImportado(f.fecha(), f.nombre(), ahora));
                }
            } catch (ServicioNoDisponibleException e) {
                log.warn("Festivos de {} sin bloquear: la API no responde, se reintentará", anio);
            }
        }
        if (bloqueados > 0) log.info("Festivos oficiales bloqueados automáticamente: {}", bloqueados);
        return bloqueados;
    }
}
