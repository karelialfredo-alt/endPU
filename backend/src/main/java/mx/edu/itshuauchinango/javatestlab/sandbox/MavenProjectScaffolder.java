package mx.edu.itshuauchinango.javatestlab.sandbox;

import mx.edu.itshuauchinango.javatestlab.config.AppProperties;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;

/**
 * Crea, por cada ejecución, un proyecto Maven "desechable" en un directorio temporal:
 *
 * <pre>
 * &lt;workDir&gt;/&lt;runId&gt;/
 *   pom.xml                              (copia de templates/pom-template.xml)
 *   src/main/java/sandbox/&lt;Clase&gt;.java   (código del usuario, paquete normalizado)
 *   src/test/java/sandbox/&lt;ClaseTest&gt;.java (clase de prueba generada por Claude)
 * </pre>
 *
 * Ese directorio se monta como volumen dentro del contenedor Docker aislado
 * (ver DockerSandboxExecutor) y se borra al terminar la ejecución.
 */
@Component
public class MavenProjectScaffolder {

    private static final String POM_TEMPLATE_CLASSPATH = "templates/pom-template.xml";

    private final AppProperties appProperties;

    public MavenProjectScaffolder(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    /**
     * @param userCode        código del usuario (se normaliza al paquete "sandbox").
     * @param userClassName   nombre del tipo público declarado en userCode.
     * @param testSource      código de la clase de prueba generada (ya debería declarar
     *                        "package sandbox;"; se normaliza igualmente por seguridad).
     * @param testClassName   nombre del tipo público declarado en testSource.
     * @return directorio raíz del proyecto Maven creado.
     */
    public Path scaffold(String userCode, String userClassName, String testSource, String testClassName) {
        try {
            Path baseDir = Path.of(appProperties.sandbox().workDir());
            Files.createDirectories(baseDir);
            Path projectDir = Files.createTempDirectory(baseDir, "run-");

            Path mainDir = projectDir.resolve("src/main/java/sandbox");
            Path testDir = projectDir.resolve("src/test/java/sandbox");
            Files.createDirectories(mainDir);
            Files.createDirectories(testDir);

            copyPomTemplate(projectDir.resolve("pom.xml"));

            Files.writeString(mainDir.resolve(userClassName + ".java"),
                    PackageNormalizer.toSandboxPackage(userCode));
            Files.writeString(testDir.resolve(testClassName + ".java"),
                    PackageNormalizer.toSandboxPackage(testSource));

            return projectDir;
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo preparar el proyecto de ejecución aislada", e);
        }
    }

    /** Sobrescribe únicamente el código fuente principal, reutilizando el resto del proyecto
     *  ya creado. Se usa en "Falso positivo" para reejecutar las mismas pruebas contra una
     *  versión del código con un defecto conocido introducido. */
    public void reemplazarCodigoPrincipal(Path projectDir, String userClassName, String nuevoCodigo) {
        try {
            Path archivo = projectDir.resolve("src/main/java/sandbox/" + userClassName + ".java");
            Files.writeString(archivo, PackageNormalizer.toSandboxPackage(nuevoCodigo));
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo sobrescribir el código para la prueba de falso positivo", e);
        }
    }

    public void limpiar(Path projectDir) {
        if (projectDir == null || !Files.exists(projectDir)) {
            return;
        }
        try (var paths = Files.walk(projectDir)) {
            paths.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                    // Best effort: es un directorio temporal del sistema operativo.
                }
            });
        } catch (IOException ignored) {
            // No debe interrumpir la respuesta al usuario por un fallo de limpieza.
        }
    }

    private void copyPomTemplate(Path destino) throws IOException {
        var recurso = new ClassPathResource(POM_TEMPLATE_CLASSPATH);
        try (var in = recurso.getInputStream()) {
            Files.copy(in, destino, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
