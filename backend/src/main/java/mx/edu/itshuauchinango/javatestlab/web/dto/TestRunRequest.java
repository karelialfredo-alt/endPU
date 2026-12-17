package mx.edu.itshuauchinango.javatestlab.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * Cuerpo de la petición POST /api/tests/run.
 *
 * @param code  fragmento de código Java a probar (tal cual lo pegó el usuario).
 * @param tests lista de tipos de prueba seleccionados, como texto (ej. "LIMITE").
 *              Se recibe como String (no como TestType) para poder devolver un error 400
 *              legible cuando el frontend envíe un valor desconocido, en vez de un 500.
 */
public record TestRunRequest(
        @NotBlank(message = "El código no puede estar vacío") String code,
        @NotEmpty(message = "Debe seleccionar al menos un tipo de prueba") List<String> tests,
        String previousCode
) {
}
