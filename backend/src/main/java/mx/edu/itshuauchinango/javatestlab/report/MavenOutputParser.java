package mx.edu.itshuauchinango.javatestlab.report;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Interpreta la salida de consola de Maven Surefire (impresa dentro del contenedor y
 * capturada por DockerSandboxExecutor) para saber si las pruebas generadas pasaron.
 * Se parsea texto de consola en vez de un XML porque el resumen final de Surefire
 * ("Results: / Tests run: X, Failures: Y, Errors: Z") es estable entre versiones y ya
 * incluye el detalle de fallas legible, que es justo lo que necesita el informe.
 */
public final class MavenOutputParser {

    private static final Pattern SUMMARY = Pattern.compile(
            "Tests run:\\s*(\\d+),\\s*Failures:\\s*(\\d+),\\s*Errors:\\s*(\\d+),\\s*Skipped:\\s*(\\d+)");

    // Maven antepone "[INFO] "/"[ERROR] " a cada línea de su propia salida (se ve así de
    // verdad al correr dentro del contenedor; el prefijo es opcional aquí solo para que
    // las pruebas puedan seguir usando texto plano sin ese prefijo).
    private static final Pattern SECTION_HEADER = Pattern.compile(
            "(?m)^(?:\\[(?:INFO|ERROR|WARN)]\\s*)?(?:Failed tests|Tests in error|Failures|Errors):\\s*$");
    private static final Pattern LOG_PREFIX = Pattern.compile("^\\[(?:INFO|ERROR|WARN)]\\s?");

    private MavenOutputParser() {
    }

    public record TestSummary(int run, int failures, int errors, int skipped) {
        public boolean allPassed() {
            return failures == 0 && errors == 0 && run > 0;
        }
    }

    /** Toma la ÚLTIMA coincidencia del patrón: Surefire imprime un resumen por clase y,
     *  al final, el resumen agregado "Results:" — ese es el que nos interesa. */
    public static Optional<TestSummary> extractSummary(String mavenOutput) {
        Matcher matcher = SUMMARY.matcher(mavenOutput);
        TestSummary ultimo = null;
        while (matcher.find()) {
            ultimo = new TestSummary(
                    Integer.parseInt(matcher.group(1)),
                    Integer.parseInt(matcher.group(2)),
                    Integer.parseInt(matcher.group(3)),
                    Integer.parseInt(matcher.group(4)));
        }
        return Optional.ofNullable(ultimo);
    }

    /** Extrae el bloque de detalle de fallas (encabezado "Failed tests:", "Tests in error:"
     *  o "Failures:" / "Errors:", según la versión de Surefire), recortado a unas pocas
     *  líneas para que la explicación del informe sea breve. */
    public static String extractFailureDetails(String mavenOutput) {
        Matcher header = SECTION_HEADER.matcher(mavenOutput);
        if (!header.find()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        int detalles = 0;
        for (String lineaCruda : mavenOutput.substring(header.end()).split("\n", -1)) {
            String linea = LOG_PREFIX.matcher(lineaCruda).replaceFirst("").trim();
            if (linea.isEmpty()) {
                if (detalles > 0) {
                    break; // línea en blanco real: fin del bloque de detalle
                }
                continue; // línea en blanco justo después del encabezado: se ignora
            }
            if (linea.startsWith("Tests run:")) {
                break; // llegamos al resumen agregado, el bloque de detalle ya terminó
            }
            sb.append(linea).append(' ');
            detalles++;
            if (detalles >= 3) {
                break;
            }
        }
        return sb.toString().trim();
    }

    /** Junta las primeras líneas "[ERROR]" de la salida de Maven, útil cuando ni siquiera
     *  hubo resumen de Surefire (falló la compilación del código o de la prueba generada). */
   
/** Junta las primeras líneas "[ERROR]" de la salida de Maven, útil cuando ni siquiera
     *  hubo resumen de Surefire (falló la compilación del código o de la prueba generada).
     *  Si no hay líneas con "[ERROR]", devuelve un extracto del final de la salida. */
    public static String extractCompileErrors(String mavenOutput) {
        if (mavenOutput == null || mavenOutput.isBlank()) {
            return "El proceso no devolvió salida de consola.";
        }

        StringBuilder sb = new StringBuilder();
        int contadas = 0;
        for (String linea : mavenOutput.split("\\R")) {
            if (linea.startsWith("[ERROR]")) {
                sb.append(linea.trim()).append(' ');
                contadas++;
                if (contadas >= 5) {
                    break;
                }
            }
        }
        String resultado = sb.toString().trim();
        if (!resultado.isBlank()) {
            return resultado;
        }

        String cola = mavenOutput.trim();
        int maxChars = 600;
        if (cola.length() > maxChars) {
            cola = "..." + cola.substring(cola.length() - maxChars);
        }
        return cola.replaceAll("\\s+", " ");
    }
}