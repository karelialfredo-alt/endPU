package mx.edu.itshuauchinango.javatestlab.sandbox;

import java.nio.file.Path;

/**
 * Resultado crudo de correr Maven dentro del contenedor aislado. Las estrategias
 * (paquete strategy) son quienes interpretan {@code output} (resumen de Surefire,
 * reportes de JaCoCo/PIT en {@code projectDir}/target) para producir un TestOutcome.
 *
 * @param exitCode   código de salida del proceso "docker run" (0 = mvn terminó sin error).
 * @param output     stdout + stderr combinados del proceso Maven dentro del contenedor.
 * @param timedOut   true si se tuvo que matar el proceso por exceder el tiempo límite.
 * @param projectDir directorio temporal (en el host) con el proyecto Maven, montado como
 *                   volumen en el contenedor; sigue existiendo tras la ejecución para que
 *                   las estrategias puedan leer target/site/jacoco o target/pit-reports.
 */
public record SandboxExecutionResult(int exitCode, String output, boolean timedOut, Path projectDir) {

    public boolean mavenSucceeded() {
        return !timedOut && exitCode == 0;
    }
}
