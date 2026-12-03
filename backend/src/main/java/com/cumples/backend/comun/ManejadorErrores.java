package com.cumples.backend.comun;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import com.cumples.backend.auth.CredencialesInvalidasException;

/**
 * Respuestas de error uniformes y sin detalles internos (nada de trazas ni
 * mensajes de Hibernate): solo códigos que el frontend traduce a ES/CA.
 */
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validacion(MethodArgumentNotValidException e) {
        Map<String, String> campos = new LinkedHashMap<>();
        for (FieldError fe : e.getBindingResult().getFieldErrors()) {
            String campo = fe.getField().equals("contactoPresente") ? "contacto" : fe.getField();
            campos.putIfAbsent(campo, codigo(fe.getCode(), fe.getDefaultMessage()));
        }
        e.getBindingResult().getGlobalErrors()
                .forEach(ge -> campos.putIfAbsent(ge.getObjectName(), ge.getCode()));
        return ResponseEntity.badRequest().body(Map.<String, Object>of("error", "validacion", "campos", campos));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class, MissingServletRequestPartException.class})
    public ResponseEntity<Map<String, Object>> malFormada(Exception e) {
        return ResponseEntity.badRequest().body(Map.<String, Object>of("error", "peticion_mal_formada"));
    }

    @ExceptionHandler(PeticionInvalidaException.class)
    public ResponseEntity<Map<String, Object>> invalida(PeticionInvalidaException e) {
        return ResponseEntity.badRequest().body(Map.<String, Object>of("error", e.getMessage()));
    }

    @ExceptionHandler(ConflictoException.class)
    public ResponseEntity<Map<String, Object>> conflicto(ConflictoException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.<String, Object>of("error", e.getMessage()));
    }

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<Map<String, Object>> credenciales(CredencialesInvalidasException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.<String, Object>of("error", e.getMessage()));
    }

    @ExceptionHandler(NoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> noEncontrado(NoEncontradoException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.<String, Object>of("error", e.getMessage()));
    }

    @ExceptionHandler(ServicioNoDisponibleException.class)
    public ResponseEntity<Map<String, Object>> noDisponible(ServicioNoDisponibleException e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.<String, Object>of("error", e.getMessage()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> demasiadoGrande(MaxUploadSizeExceededException e) {
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).body(Map.<String, Object>of("error", "archivo_demasiado_grande"));
    }

    /**
     * El navegador se fue a mitad de respuesta (cerró la pestaña o perdió la conexión). Es lo normal en
     * las conexiones en directo del panel y del calendario: no es un error de la aplicación, así que no se
     * anota como ERROR (no salta la alerta) ni se intenta responder, porque ya no hay nadie al otro lado.
     */
    @ExceptionHandler(AsyncRequestNotUsableException.class)
    public void clienteDesconectado(AsyncRequestNotUsableException e) {
        log.debug("Cliente desconectado: {}", e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> inesperado(Exception e) {
        log.error("Error no controlado", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.<String, Object>of("error", "error_interno"));
    }

    /** "NotBlank" → "obligatorio", etc. Si la anotación trae un código propio, se usa ese. */
    private static String codigo(String anotacion, String mensaje) {
        if (mensaje != null && mensaje.matches("^[a-z_]+$")) return mensaje;
        return switch (anotacion == null ? "" : anotacion) {
            case "NotBlank", "NotNull" -> "obligatorio";
            case "Size" -> "longitud_invalida";
            case "Email" -> "email_invalido";
            case "Pattern" -> "formato_invalido";
            case "Future" -> "fecha_pasada";
            case "AssertTrue" -> "debe_aceptarse";
            default -> "invalido";
        };
    }
}
