package mx.edu.itshuauchinango.javatestlab.web;

import java.time.Instant;

/**
 * Forma estándar de error devuelta por el @ControllerAdvice para cualquier falla que
 * no sea un resultado de prueba (validación de la petición, errores inesperados, etc.).
 */
public record ApiError(Instant timestamp, int status, String error, String message) {

    public static ApiError of(int status, String error, String message) {
        return new ApiError(Instant.now(), status, error, message);
    }
}
