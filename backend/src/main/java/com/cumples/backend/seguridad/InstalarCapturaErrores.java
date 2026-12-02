package com.cumples.backend.seguridad;

import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;

/** Engancha {@link CapturaErrores} al log raíz cuando la aplicación ya ha arrancado. */
@Component
class InstalarCapturaErrores implements ApplicationListener<ApplicationReadyEvent> {

    private final RegistroSeguridad registro;

    InstalarCapturaErrores(RegistroSeguridad registro) {
        this.registro = registro;
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent evento) {
        if (!(LoggerFactory.getILoggerFactory() instanceof LoggerContext contexto)) return;
        Logger raiz = contexto.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        if (raiz.getAppender(CapturaErrores.NOMBRE) != null) return;
        CapturaErrores captura = new CapturaErrores(registro);
        captura.setName(CapturaErrores.NOMBRE);
        captura.setContext(contexto);
        captura.start();
        raiz.addAppender(captura);
    }
}
