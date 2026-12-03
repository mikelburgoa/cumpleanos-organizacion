package com.cumples.backend.calendario;

import java.time.YearMonth;

/** Ha cambiado la disponibilidad de algún día de este mes (se ha bloqueado o liberado). */
public record CalendarioCambiadoEvent(YearMonth mes) { }
