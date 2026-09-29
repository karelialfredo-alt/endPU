package mx.edu.itshuauchinango.javatestlab.sandbox;

import mx.edu.itshuauchinango.javatestlab.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Ejecuta comandos Maven dentro de un contenedor Docker efímero y aislado:
 * <ul>
 *   <li>{@code --network none}: sin acceso a red (Maven corre en modo offline, -o,
 *       contra el repositorio .m2 precargado en la imagen, ver Dockerfile.sandbox-base).</li>
 *   <li>{@code --memory}: límite de memoria configurable (por defecto 512m).</li>
 *   <li>{@code -v <projectDir>:/workspace}: el ÚNICO acceso a disco es ese directorio
 *       temporal por ejecución, que se borra al terminar (MavenProjectScaffolder#limpiar).</li>
 *   <li>{@code --rm}: el contenedor se destruye solo al terminar, no deja rastro.</li>
 * </ul>
 * El tiempo límite se aplica desde el lado del host (Process#waitFor con timeout); si se
 * excede, se mata el contenedor de forma forzosa.
 */
@Component
public class DockerSandboxExecutor {

    private static final Logger log = LoggerFactory.getLogger(DockerSandboxExecutor.class);

    private final AppProperties appProperties;

    public DockerSandboxExecutor(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public SandboxExecutionResult run(Path projectDir, List<String> mavenGoals, Duration timeout) {
        List<String> command = new ArrayList<>(List.of(
                "docker", "run", "--rm",
                "--network", "none",
                "--memory", appProperties.sandbox().memoryLimit(),
                "-v", projectDir.toAbsolutePath() + ":/workspace",
                "-w", "/workspace",
                appProperties.sandbox().dockerImage(),
                "mvn", "-o", "-B", "-fae"
        ));
        command.addAll(mavenGoals);

        log.debug("Ejecutando en sandbox: {}", command);

        ProcessBuilder builder = new ProcessBuilder(command).redirectErrorStream(true);
        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            throw new SandboxExecutionException(
                    "No se pudo iniciar Docker. ¿Está Docker Desktop corriendo y accesible? Detalle: " + e.getMessage(), e);
        }

        StringBuilder output = new StringBuilder();
        Thread readerThread = new Thread(() -> drainOutput(process, output), "sandbox-output-reader");
        readerThread.setDaemon(true);
        readerThread.start();

        boolean terminoATiempo;
        try {
            terminoATiempo = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
            throw new SandboxExecutionException("Ejecución interrumpida", e);
        }

        boolean timedOut = !terminoATiempo;
        if (timedOut) {
            process.destroyForcibly();
        }

        try {
            readerThread.join(Duration.ofSeconds(5).toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        int exitCode = timedOut ? -1 : process.exitValue();
        return new SandboxExecutionResult(exitCode, output.toString(), timedOut, projectDir);
    }

    private void drainOutput(Process process, StringBuilder destino) {
        try (var reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = reader.readLine()) != null) {
                destino.append(linea).append('\n');
            }
        } catch (IOException ignored) {
            // El proceso pudo haber sido destruido a la fuerza por timeout; no es un error a reportar.
        }
    }
}
