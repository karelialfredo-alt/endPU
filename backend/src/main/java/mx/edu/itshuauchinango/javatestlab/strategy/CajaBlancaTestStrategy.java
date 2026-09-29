package mx.edu.itshuauchinango.javatestlab.strategy;

import mx.edu.itshuauchinango.javatestlab.config.AppProperties;
import mx.edu.itshuauchinango.javatestlab.orchestration.TestOutcome;
import mx.edu.itshuauchinango.javatestlab.report.JacocoReportParser;
import mx.edu.itshuauchinango.javatestlab.report.MavenOutputParser;
import mx.edu.itshuauchinango.javatestlab.sandbox.DockerSandboxExecutor;
import mx.edu.itshuauchinango.javatestlab.sandbox.MavenProjectScaffolder;
import mx.edu.itshuauchinango.javatestlab.sandbox.SandboxExecutionException;
import mx.edu.itshuauchinango.javatestlab.sandbox.SandboxExecutionResult;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.List;

/**
 * Caja blanca: cobertura de sentencias y ramas medida con JaCoCo. Falla si la cobertura de
 * ramas es menor al umbral configurable (app.thresholds.branch-coverage-percent, 80% por defecto).
 *
 * A diferencia de las demás estrategias, agrega explícitamente el goal "jacoco:report" y
 * la bandera "-Dmaven.test.failure.ignore=true": en un proyecto de un solo módulo, si
 * Surefire falla el build se detiene ahí mismo y "jacoco:report" nunca llega a ejecutarse,
 * aunque esté ligado a la fase "test" en la plantilla de pom (verificado con Docker real).
 */
@Component
public class CajaBlancaTestStrategy extends AbstractMavenTestStrategy {

    private final JacocoReportParser jacocoReportParser;

    public CajaBlancaTestStrategy(MavenProjectScaffolder scaffolder, DockerSandboxExecutor executor,
                                   AppProperties appProperties, JacocoReportParser jacocoReportParser) {
        super(scaffolder, executor, appProperties);
        this.jacocoReportParser = jacocoReportParser;
    }

    @Override
    public TestType getType() {
        return TestType.CAJA_BLANCA;
    }

    @Override
    protected List<String> mavenGoals(ExecutionContext context) {
        // No hace falta pedir "jacoco:report" aparte: la plantilla de pom ya lo liga a la
        // fase "test". Lo único necesario es "-Dmaven.test.failure.ignore=true" para que,
        // si Surefire encuentra fallas, la fase "test" igual se dé por completada (en vez
        // de abortar el build ahí mismo) y jacoco:report SÍ llegue a ejecutarse.
        return List.of(
                "test", "-Dtest=" + context.generatedTest().className(),
                "-Dmaven.test.failure.ignore=true");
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
                        "Se agotó el tiempo límite (%d s) durante la ejecución.".formatted(timeout().toSeconds()));
            }

            var resumenOpt = MavenOutputParser.extractSummary(result.output());
            if (resumenOpt.isEmpty()) {
                return TestOutcome.error(
                        "No se pudo compilar o ejecutar la prueba generada: " +
                                MavenOutputParser.extractCompileErrors(result.output()));
            }

            var coverageOpt = jacocoReportParser.parseBranchCoverage(projectDir);
            if (coverageOpt.isEmpty()) {
                return TestOutcome.error("No se generó el reporte de cobertura de JaCoCo.");
            }

            var coverage = coverageOpt.get();
            int umbral = appProperties.thresholds().branchCoveragePercent();
            boolean cubreLoSuficiente = coverage.percent() >= umbral;
            boolean pruebasPasaron = resumenOpt.get().allPassed();

            if (cubreLoSuficiente && pruebasPasaron) {
                return TestOutcome.ok();
            }
            if (!cubreLoSuficiente) {
                return TestOutcome.failed(
                        "Cobertura de ramas: %.1f%% (%d/%d cubiertas), umbral requerido: %d%%."
                                .formatted(coverage.percent(), coverage.covered(), coverage.total(), umbral));
            }
            return TestOutcome.failed(
                    "La cobertura alcanzó %.1f%%, pero algunas pruebas generadas fallaron: %s"
                            .formatted(coverage.percent(), MavenOutputParser.extractFailureDetails(result.output())));
        } catch (SandboxExecutionException e) {
            return TestOutcome.error(e.getMessage());
        } catch (Exception e) {
            return TestOutcome.error("Error inesperado al medir la cobertura: " + e.getMessage());
        } finally {
            scaffolder.limpiar(projectDir);
        }
    }
}
