package mx.edu.itshuauchinango.javatestlab.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.stream.Collectors;

/**
 * Manejo centralizado de errores de la API (requisito del enunciado). Traduce cualquier
 * excepción no controlada por un tipo de prueba concreto (esas se capturan dentro de cada
 * Strategy y se devuelven como fila "ERROR" del informe) a una respuesta HTTP consistente.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Errores de validación de @Valid en el cuerpo de la petición (ej. código vacío). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
        String detalle = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return ResponseEntity.badRequest()
                .body(ApiError.of(400, "Solicitud inválida", detalle));
    }

    /** Argumentos inválidos lanzados explícitamente por la lógica de negocio. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest()
                .body(ApiError.of(400, "Solicitud inválida", ex.getMessage()));
    }

    /** Cualquier otro error no anticipado: se registra completo en el log del servidor,
     *  pero al cliente se le devuelve un mensaje genérico (sin detalles internos). */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex) {
        log.error("Error no controlado al procesar la petición", ex);
        return ResponseEntity.internalServerError()
                .body(ApiError.of(500, "Error interno",
                        "Ocurrió un error inesperado en el servidor. Revisa los logs del backend."));
    }
}
