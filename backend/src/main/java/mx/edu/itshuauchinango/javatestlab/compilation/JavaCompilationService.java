package mx.edu.itshuauchinango.javatestlab.compilation;

import org.springframework.stereotype.Service;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Valida que el fragmento pegado por el usuario compile ANTES de gastar una llamada a
 * Gemini o de levantar un contenedor de ejecución. Usa javax.tools.JavaCompiler (el mismo
 * compilador "javac" embebido en el JDK), tal como pide el enunciado.
 */
@Service
public class JavaCompilationService {

    /**
     * Intenta compilar el código fuente. No ejecuta nada: solo valida sintaxis y tipos.
     */
    public CompilationResult compile(String javaSource) {
        String className;
        try {
            className = SourceClassNameExtractor.extract(javaSource);
        } catch (IllegalArgumentException ex) {
            return CompilationResult.failure(ex.getMessage());
        }

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            // Ocurre si la aplicación corre con un JRE en vez de un JDK.
            return CompilationResult.failure(
                    "El servidor no tiene un JDK disponible (se requiere JDK, no solo JRE) " +
                            "para validar la compilación.");
        }

        Path scratchDir;
        try {
            scratchDir = Files.createTempDirectory("java-test-lab-compile-check-");
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo crear el directorio temporal de compilación", e);
        }

        try {
            Path sourceFile = scratchDir.resolve(className + ".java");
            Files.writeString(sourceFile, javaSource, StandardOpenOption.CREATE_NEW);

            DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
            StandardJavaFileManager fileManager =
                    compiler.getStandardFileManager(diagnostics, Locale.forLanguageTag("es"), null);

            Iterable<? extends JavaFileObject> compilationUnits =
                    fileManager.getJavaFileObjectsFromPaths(List.of(sourceFile));

            StringWriter compilerOutput = new StringWriter();
            List<String> options = List.of("-d", scratchDir.toString());

            boolean ok = compiler.getTask(compilerOutput, fileManager, diagnostics, options, null, compilationUnits)
                    .call();

            fileManager.close();

            if (!ok) {
                String detalle = diagnostics.getDiagnostics().stream()
                        .map(this::formatDiagnostic)
                        .collect(Collectors.joining("\n"));
                if (detalle.isBlank()) {
                    detalle = compilerOutput.toString();
                }
                return CompilationResult.failure(detalle);
            }
            return CompilationResult.success(className);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo escribir el código fuente temporal", e);
        } finally {
            borrarRecursivo(scratchDir);
        }
    }

    private String formatDiagnostic(Diagnostic<? extends JavaFileObject> d) {
        long linea = d.getLineNumber();
        String ubicacion = linea >= 0 ? "línea " + linea : "ubicación desconocida";
        return "[%s] %s: %s".formatted(d.getKind(), ubicacion, d.getMessage(Locale.forLanguageTag("es")));
    }

    private void borrarRecursivo(Path dir) {
        try (var paths = Files.walk(dir)) {
            paths.sorted((a, b) -> b.compareTo(a)) // borra archivos antes que carpetas
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                            // Directorio temporal del SO: si falla la limpieza no es crítico.
                        }
                    });
        } catch (IOException ignored) {
            // No impide devolver el resultado de compilación al usuario.
        }
    }
}
