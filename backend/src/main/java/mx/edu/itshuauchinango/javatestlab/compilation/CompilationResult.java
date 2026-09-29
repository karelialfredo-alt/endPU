package mx.edu.itshuauchinango.javatestlab.compilation;

/**
 * Resultado de intentar compilar el fragmento pegado por el usuario.
 *
 * @param success          true si compiló sin errores (puede tener warnings).
 * @param className        nombre de la clase/interfaz/enum/record público detectado en el
 *                          código fuente (null si no compiló o no se pudo detectar).
 * @param diagnosticsText  salida legible del compilador (errores de sintaxis, tipos, etc.),
 *                         vacía si compiló correctamente.
 */
public record CompilationResult(boolean success, String className, String diagnosticsText) {

    public static CompilationResult success(String className) {
        return new CompilationResult(true, className, "");
    }

    public static CompilationResult failure(String diagnosticsText) {
        return new CompilationResult(false, null, diagnosticsText);
    }
}
