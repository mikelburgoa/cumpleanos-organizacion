package com.cumples.backend.calendario;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

/**
 * Qué días se pueden reservar. Un día está libre si es posterior a hoy y no tiene un
 * {@link DiaBloqueado} (fiesta confirmada, cierre manual o festivo). Solo se consulta hasta
 * {@value #MESES_MAXIMOS} meses vista. Lo usan el calendario público, el formulario y el panel.
 */
@Service
public class DisponibilidadService {

    public static final int MESES_MAXIMOS = 18;

    private final DiaBloqueadoRepository dias;
    private final FestivoImportadoRepository festivos;
    private final Clock reloj;

    public DisponibilidadService(DiaBloqueadoRepository dias, FestivoImportadoRepository festivos, Clock reloj) {
        this.dias = dias;
        this.festivos = festivos;
        this.reloj = reloj;
    }

    /**
     * Días cerrados del mes (bloqueados sin ser una fiesta): vacaciones o festivos.
     * El motivo que escribe la organizadora es privado y NO se envía; solo el nombre del festivo oficial,
     * que es información pública.
     */
    public List<Cerrado> diasCerrados(YearMonth mes) {
        java.util.Map<LocalDate, String> nombres = festivos.findByFechaBetween(mes.atDay(1), mes.atEndOfMonth()).stream()
                .collect(Collectors.toMap(FestivoImportado::getFecha, f -> f.getNombre() == null ? "" : f.getNombre()));
        return dias.findByFechaBetweenOrderByFecha(mes.atDay(1), mes.atEndOfMonth()).stream()
                .filter(d -> d.getSolicitudId() == null)
                .map(d -> new Cerrado(d.getFecha(), nombres.get(d.getFecha())))
                .toList();
    }

    /** festivo: nombre del festivo oficial, o null si es un cierre (vacaciones, etc.). */
    public record Cerrado(LocalDate fecha, String festivo) { }

    public LocalDate hoy() {
        return LocalDate.now(reloj);
    }

    public boolean mesPermitido(YearMonth mes) {
        YearMonth actual = YearMonth.now(reloj);
        return !mes.isBefore(actual) && !mes.isAfter(actual.plusMonths(MESES_MAXIMOS));
    }

    public List<LocalDate> diasOcupados(YearMonth mes) {
        return dias.findByFechaBetweenOrderByFecha(mes.atDay(1), mes.atEndOfMonth())
                .stream().map(DiaBloqueado::getFecha).toList();
    }

    public boolean estaLibre(LocalDate fecha) {
        return fecha.isAfter(hoy()) && !dias.existsById(fecha);
    }

    /**
     * Sábados libres que quedan en el mes actual (a partir de mañana).
     * Si ya no queda ninguno por calendario, se mira el mes siguiente.
     */
    public ResumenSabados resumenSabados() {
        YearMonth mes = YearMonth.now(reloj);
        if (sabadosRestantes(mes).isEmpty()) {
            mes = mes.plusMonths(1);
        }
        Set<LocalDate> ocupados = Set.copyOf(diasOcupados(mes));
        long libres = sabadosRestantes(mes).stream().filter(d -> !ocupados.contains(d)).count();
        return new ResumenSabados(mes.toString(), mes.getMonthValue() - 1, (int) libres);
    }

    private List<LocalDate> sabadosRestantes(YearMonth mes) {
        LocalDate manana = hoy().plusDays(1);
        return mes.atDay(1).datesUntil(mes.atEndOfMonth().plusDays(1))
                .filter(d -> d.getDayOfWeek() == DayOfWeek.SATURDAY)
                .filter(d -> !d.isBefore(manana))
                .collect(Collectors.toList());
    }

    /** mesIndice: 0 = enero, como espera el frontend. */
    public record ResumenSabados(String mes, int mesIndice, int sabadosLibres) { }
}
