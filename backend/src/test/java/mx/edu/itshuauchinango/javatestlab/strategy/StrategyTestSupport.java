package mx.edu.itshuauchinango.javatestlab.strategy;

import mx.edu.itshuauchinango.javatestlab.config.AppProperties;
import mx.edu.itshuauchinango.javatestlab.generation.GeneratedTestSuite;

import java.nio.file.Path;

/**
 * Helpers compartidos por las pruebas de las estrategias, para no repetir en cada test la
 * construcción de AppProperties (un record de configuración) ni del ExecutionContext de
 * ejemplo. No es una clase de prueba en sí misma (no tiene @Test ni sufijo "...Test").
 */
public final class StrategyTestSupport {

    private StrategyTestSupport() {
    }

    public static AppProperties appProperties() {
        return new AppProperties(
                new AppProperties.Cors("http://localhost:5173"),
                new AppProperties.Gemini("clave-de-prueba", "gemini-3.5-flash-lite", "https://generativelanguage.googleapis.com", 60),
                new AppProperties.Sandbox("java-test-lab-sandbox:latest", "512m", System.getProperty("java.io.tmpdir")),
                new AppProperties.Timeouts(30, 180),
                new AppProperties.Thresholds(80, 70)
        );
    }

    public static ExecutionContext contextoDeEjemplo() {
        return new ExecutionContext(
                "public class Foo { public int identidad(int x) { return x; } }",
                "Foo",
                new GeneratedTestSuite.GeneratedClass("FooTest", "package sandbox;\nclass FooTest {}")
        );
    }

    public static Path directorioFalso() {
        return Path.of(System.getProperty("java.io.tmpdir"), "sandbox-test-fake-dir");
    }
}
