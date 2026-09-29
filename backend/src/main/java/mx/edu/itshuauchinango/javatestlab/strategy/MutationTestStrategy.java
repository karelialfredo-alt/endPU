package mx.edu.itshuauchinango.javatestlab.strategy;

import mx.edu.itshuauchinango.javatestlab.config.AppProperties;
import mx.edu.itshuauchinango.javatestlab.orchestration.TestOutcome;
import mx.edu.itshuauchinango.javatestlab.report.MavenOutputParser;
import mx.edu.itshuauchinango.javatestlab.report.PitestReportParser;
import mx.edu.itshuauchinango.javatestlab.sandbox.DockerSandboxExecutor;
import mx.edu.itshuauchinango.javatestlab.sandbox.MavenProjectScaffolder;
import mx.edu.itshuauchinango.javatestlab.sandbox.SandboxExecutionException;
import mx.edu.itshuauchinango.javatestlab.sandbox.SandboxExecutionResult;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

/**
 * Mutation test: ejecuta PIT sobre la clase de prueba generada. Falla si el "mutation
 * score" es menor al umbral configurable (70% por defecto), indicando los mutantes
 * sobrevivientes. Usa un tiempo límite propio, mayor al del resto de los tipos de prueba,
 * porque levantar Maven + PIT es sensiblemente más lento (ver app.timeouts.mutation-seconds).
 */
@Component
public class MutationTestStrategy extends AbstractMavenTestStrategy {

    private final PitestReportParser pitestReportParser;

    public MutationTestStrategy(MavenProjectScaffolder scaffolder, DockerSandboxExecutor executor,
                                 AppProperties appProperties, PitestReportParser pitestReportParser) {
        super(scaffolder, executor, appProperties);
        this.pitestReportParser = pitestReportParser;
    }

    @Override
    public TestType getType() {
        return TestType.MUTATION;
    }

    @Override
    protected List<String> mavenGoals(ExecutionContext context) {
        // "test-compile" asegura que el código y la prueba estén compilados antes de
        // invocar el goal del plugin de PIT de forma directa.
        return List.of("test-compile", "org.pitest:pitest-maven:mutationCoverage");
    }

    @Override
    protected Duration timeout() {
        return appProperties.timeouts().mutationTimeout();
    }

    @Override
    public TestOutcome execute(ExecutionContext context) {
        Path projectDir = null;
        try {
            projectDir = scaffolder.scaffold(
                    context.userCode(), context.userClassName(),
                    context.generatedTest().source(), context.generatedTest().className());

            SandboxExecutionResult result = executor.run(projectDir, mavenGoals(context), timeout());

            if (result.timedOut()) {
                return TestOutcome.error(
                        "Se agotó el tiempo límite de mutation test (%d s).".formatted(timeout().toSeconds()));
            }
            if (!result.mavenSucceeded()) {
                // Motivos típicos (verificados con Docker real): un error de compilación,
                // o que PIT exige una "suite verde" — si la prueba generada ya falla
                // contra el código SIN mutar, PIT se niega a correr y lo reporta así.
                return TestOutcome.error(
                        "No se pudo ejecutar mutation test (código/prueba que no compila, o " +
                                "la prueba generada no pasa contra el código original): " +
                                MavenOutputParser.extractCompileErrors(result.output()));
            }

            var mutationOpt = pitestReportParser.parse(projectDir);
            if (mutationOpt.isEmpty()) {
                return TestOutcome.error("No se generó el reporte de PIT (target/pit-reports/mutations.xml).");
            }

            var mutacion = mutationOpt.get();
            int umbral = appProperties.thresholds().mutationScorePercent();
            double score = mutacion.scorePercent();

            if (score >= umbral) {
                return TestOutcome.ok();
            }

            String sobrevivientes = String.join(" | ", mutacion.mutantesSobrevivientes());
            return TestOutcome.failed(
                    "Mutation score: %.1f%% (%d/%d mutantes eliminados), umbral requerido: %d%%. Sobrevivientes: %s"
                            .formatted(score, mutacion.killed(), mutacion.total(), umbral, sobrevivientes));
        } catch (SandboxExecutionException e) {
            return TestOutcome.error(e.getMessage());
        } catch (Exception e) {
            return TestOutcome.error("Error inesperado al ejecutar mutation test: " + e.getMessage());
        } finally {
            scaffolder.limpiar(projectDir);
        }
    }
}
