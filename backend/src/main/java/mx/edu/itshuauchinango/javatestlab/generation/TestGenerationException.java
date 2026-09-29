package mx.edu.itshuauchinango.javatestlab.generation;

/**
 * Cualquier problema al generar las pruebas con el modelo de lenguaje (clave faltante,
 * fallo de red, respuesta con formato inesperado). Las estrategias la capturan y la
 * traducen a una fila "ERROR" (⚠️ NO EJECUTADA) del informe, en vez de tumbar toda la
 * petición.
 */
public class TestGenerationException extends RuntimeException {

    public TestGenerationException(String message) {
        super(message);
    }

    public TestGenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}
