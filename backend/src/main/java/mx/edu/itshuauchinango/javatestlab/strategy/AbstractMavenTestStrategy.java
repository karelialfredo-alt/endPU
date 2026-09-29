package mx.edu.itshuauchinango.javatestlab.strategy;

import mx.edu.itshuauchinango.javatestlab.config.AppProperties;
import mx.edu.itshuauchinango.javatestlab.orchestration.TestOutcome;
import mx.edu.itshuauchinango.javatestlab.report.MavenOutputParser;
import mx.edu.itshuauchinango.javatestlab.sandbox.DockerSandboxExecutor;
import mx.edu.itshuauchinango.javatestlab.sandbox.MavenProjectScaffolder;
import mx.edu.itshuauchinango.javatestlab.sandbox.SandboxExecutionException;
import mx.edu.itshuauchinango.javatestlab.sandbox.SandboxExecutionResult;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

/**
 * Flujo común a los tipos de prueba que se reducen a "compilar el código del usuario junto
 * con UNA clase de prueba generada, correrla con Maven/Surefire y reportar pasa/falla":
 * Límite, Caja negra, Caja gris, Excepción, Estado y Positiva.
 *
 * Caja blanca, Falso positivo y Mutation test necesitan pasos adicionales (cobertura,
 * doble ejecución con defecto inyectado, PIT) y por eso no extienden esta clase, aunque sí
 * implementan la misma interfaz TestStrategy.
 */
public abstract class AbstractMavenTestStrategy implements TestStrategy {

    protected final MavenProjectScaffolder scaffolder;
    protected final DockerSandboxExecutor executor;
    protected final AppProperties appProperties;

    protected AbstractMavenTestStrategy(MavenProjectScaffolder scaffolder,
                                         DockerSandboxExecutor executor,
                                         AppProperties appProperties) {
        this.scaffolder = scaffolder;
        this.executor = executor;
        this.appProperties = appProperties;
    }

    @Override
    public TestOutcome execute(ExecutionContext context) {
        Path projectDir = null;
        try {
            projectDir = scaffolder.scaffold(
                    context.userCode(), context.userClassName(),
                    context.generatedTest().source(), context.generatedTest().className());

            SandboxExecutionResult result = executor.run(projectDir, mavenGoals(context), timeout());
            return interpretar(result);
        } catch (SandboxExecutionException e) {
            return TestOutcome.error(e.getMessage());
        } catch (Exception e) {
            return TestOutcome.error("Error inesperado al ejecutar la prueba \"" + getType().label() + "\": " + e.getMessage());
        } finally {
            scaffolder.limpiar(projectDir);
        }
    }

    protected List<String> mavenGoals(ExecutionContext context) {
        return List.of("test", "-Dtest=" + context.generatedTest().className());
    }

    protected Duration timeout() {
        return appProperties.timeouts().defaultTimeout();
    }

    protected TestOutcome interpretar(SandboxExecutionResult result) {
        if (result.timedOut()) {
            return TestOutcome.error(
                    "Se agotó el tiempo límite (%d s) durante la ejecución.".formatted(timeout().toSeconds()));
        }

        var resumenOpt = MavenOutputParser.extractSummary(result.output());
        if (resumenOpt.isEmpty()) {
            return TestOutcome.error(
                    "No se pudo compilar o ejecutar la prueba generada: " +
                            MavenOutputParser.extractCompileErrors(result.output()));
        }

        var resumen = resumenOpt.get();
        if (resumen.allPassed()) {
            return TestOutcome.ok();
        }

        String detalle = MavenOutputParser.extractFailureDetails(result.output());
        return TestOutcome.failed(detalle.isBlank()
                ? "%d de %d casos fallaron.".formatted(resumen.failures() + resumen.errors(), resumen.run())
                : detalle);
    }
}
