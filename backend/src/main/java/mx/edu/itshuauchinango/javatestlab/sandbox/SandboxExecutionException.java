package mx.edu.itshuauchinango.javatestlab.sandbox;

/**
 * Problema de infraestructura al intentar ejecutar el sandbox (Docker no disponible,
 * proceso interrumpido, etc.), distinto de que las pruebas del usuario fallen.
 */
public class SandboxExecutionException extends RuntimeException {

    public SandboxExecutionException(String message, Throwable cause) {
        super(message, cause);
    }
}
