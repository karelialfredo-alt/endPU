package mx.edu.itshuauchinango.javatestlab.web.dto;

/**
 * Una fila del informe devuelto por POST /api/tests/run.
 *
 * @param type        tipo de prueba (nombre del enum TestType), para que el frontend
 *                     empareje la fila con la casilla que el usuario marcó.
 * @param status      "OK" (pasó), "FAILED" (se ejecutó pero falló) o "ERROR"
 *                     (no se pudo ejecutar: error de compilación, timeout, etc.).
 * @param explanation vacío cuando status es "OK"; 1-3 líneas explicando el motivo en los
 *                     otros dos casos (valor esperado/obtenido, % de cobertura, mutantes
 *                     sobrevivientes, motivo del error, etc.).
 */
public record TestResultResponse(String type, String status, String explanation) {

    public static TestResultResponse ok(String type) {
        return new TestResultResponse(type, "OK", "");
    }

    public static TestResultResponse failed(String type, String explanation) {
        return new TestResultResponse(type, "FAILED", explanation);
    }

    public static TestResultResponse error(String type, String explanation) {
        return new TestResultResponse(type, "ERROR", explanation);
    }
}
