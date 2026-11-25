package com.cumples.backend.privacidad;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cumples.backend.auth.RestablecimientoPasswordRepository;
import com.cumples.backend.calendario.DiaBloqueadoRepository;
import com.cumples.backend.opinion.OpinionRepository;
import com.cumples.backend.solicitud.SolicitudRepository;

/**
 * Cumple lo que dice la política de privacidad: los datos personales se guardan solo el
 * tiempo necesario. Se ejecuta poco después de cada arranque y luego una vez al día.
 *
 * <p>¿Por qué no "a las 3 de la madrugada"? En el plan gratis de Render el servidor se duerme
 * cuando no hay visitas, así que una hora fija podría no llegar nunca. Al despertar, se ejecuta.
 */
@Service
public class LimpiezaDatos {

    static final String ANONIMO = "Anonimizada";

    private static final Logger log = LoggerFactory.getLogger(LimpiezaDatos.class);

    private final SolicitudRepository solicitudes;
    private final OpinionRepository opiniones;
    private final DiaBloqueadoRepository dias;
    private final RestablecimientoPasswordRepository enlaces;
    private final Clock reloj;
    private final int mesesTrasFiesta;
    private final int mesesDescartadas;

    public LimpiezaDatos(SolicitudRepository solicitudes, OpinionRepository opiniones, DiaBloqueadoRepository dias,
                         RestablecimientoPasswordRepository enlaces, Clock reloj,
                         @Value("${app.limpieza.meses-tras-fiesta:12}") int mesesTrasFiesta,
                         @Value("${app.limpieza.meses-descartadas:3}") int mesesDescartadas) {
        this.solicitudes = solicitudes;
        this.opiniones = opiniones;
        this.dias = dias;
        this.enlaces = enlaces;
        this.reloj = reloj;
        this.mesesTrasFiesta = mesesTrasFiesta;
        this.mesesDescartadas = mesesDescartadas;
    }

    public record Resultado(int solicitudesAnonimizadas, int invitacionesBorradas, int rechazadasBorradas, int diasBorrados,
                            int enlacesBorrados) { }

    @Scheduled(initialDelayString = "PT2M", fixedDelayString = "PT24H")
    @Transactional
    public Resultado ejecutar() {
        Instant ahora = Instant.now(reloj);
        ZoneId zona = reloj.getZone();
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate limiteFiestas = hoy.minus(Period.ofMonths(mesesTrasFiesta));
        Instant limiteDescartadas = hoy.minus(Period.ofMonths(mesesDescartadas)).atStartOfDay(zona).toInstant();

        Resultado r = new Resultado(
                solicitudes.anonimizarAntiguas(ANONIMO, limiteFiestas, limiteDescartadas),
                opiniones.borrarInvitacionesCaducadas(ahora),
                opiniones.borrarRechazadasAntiguas(limiteDescartadas),
                dias.borrarAnterioresA(limiteFiestas),
                enlaces.borrarCaducados(ahora));

        // Solo números, nunca datos personales en el log
        log.info("Limpieza de datos: {} solicitudes anonimizadas, {} invitaciones caducadas borradas, "
                + "{} opiniones rechazadas borradas, {} días bloqueados antiguos borrados, {} enlaces de contraseña caducados borrados",
                r.solicitudesAnonimizadas(), r.invitacionesBorradas(), r.rechazadasBorradas(), r.diasBorrados(), r.enlacesBorrados());
        return r;
    }
}
