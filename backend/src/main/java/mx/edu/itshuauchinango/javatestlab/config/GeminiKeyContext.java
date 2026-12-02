package mx.edu.itshuauchinango.javatestlab.config;

/**
 * Guarda la clave de Gemini que llega en la peticion actual (cabecera X-Gemini-Key).
 * Vive solo durante esa peticion y nunca se escribe en logs ni en disco.
 */
public final class GeminiKeyContext {

    private static final ThreadLocal<String> CLAVE = new ThreadLocal<>();

    private GeminiKeyContext() {
    }

    public static void set(String clave) {
        CLAVE.set(clave);
    }

    public static String get() {
        return CLAVE.get();
    }

    public static void clear() {
        CLAVE.remove();
    }
}