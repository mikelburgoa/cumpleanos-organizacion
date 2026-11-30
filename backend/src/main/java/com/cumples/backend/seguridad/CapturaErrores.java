package com.cumples.backend.seguridad;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.core.AppenderBase;

/**
 * «Oyente» de Logback: cada línea de log de nivel ERROR (de cualquier parte de la aplicación,
 * también de librerías) se guarda como evento ERROR_APLICACION. Así los errores quedan en la base
 * de datos y disparan el aviso por email. Lo instala {@link InstalarCapturaErrores}.
 */
class CapturaErrores extends AppenderBase<ILoggingEvent> {

    static final String NOMBRE = "CAPTURA_ERRORES";
    private static final String PROPIO = CapturaErrores.class.getPackageName();

    private final RegistroSeguridad registro;

    CapturaErrores(RegistroSeguridad registro) {
        this.registro = registro;
    }

    @Override
    protected void append(ILoggingEvent ev) {
        if (!ev.getLevel().isGreaterOrEqual(Level.ERROR)) return;
        if (ev.getLoggerName() != null && ev.getLoggerName().startsWith(PROPIO)) return; // evita dar vueltas
        try {
            registro.anotar(TipoEvento.ERROR_APLICACION, ev.getMDCPropertyMap().get(FiltroContextoLog.IP), describir(ev));
        } catch (RuntimeException ignorada) {
            // Nunca romper el log por culpa del registro
        }
    }

    static String describir(ILoggingEvent ev) {
        String origen = ev.getLoggerName() == null ? "?" : ev.getLoggerName().substring(ev.getLoggerName().lastIndexOf('.') + 1);
        StringBuilder sb = new StringBuilder(origen).append(": ").append(ev.getFormattedMessage());
        IThrowableProxy t = ev.getThrowableProxy();
        if (t != null) {
            sb.append(" | ").append(t.getClassName());
            if (t.getMessage() != null) sb.append(": ").append(t.getMessage());
        }
        return sb.toString();
    }
}
