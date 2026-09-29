package mx.edu.itshuauchinango.javatestlab.strategy;

import mx.edu.itshuauchinango.javatestlab.orchestration.TestOutcome;
import mx.edu.itshuauchinango.javatestlab.report.JacocoReportParser;
import mx.edu.itshuauchinango.javatestlab.sandbox.DockerSandboxExecutor;
import mx.edu.itshuauchinango.javatestlab.sandbox.MavenProjectScaffolder;
import mx.edu.itshuauchinango.javatestlab.sandbox.SandboxExecutionResult;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CajaBlancaTestStrategyTest {

    private final MavenProjectScaffolder scaffolder = mock(MavenProjectScaffolder.class);
    private final DockerSandboxExecutor executor = mock(DockerSandboxExecutor.class);
    private final JacocoReportParser jacocoReportParser = mock(JacocoReportParser.class);
    // Umbral por defecto en StrategyTestSupport: 80% de cobertura de ramas.
    private final CajaBlancaTestStrategy strategy = new CajaBlancaTestStrategy(
            scaffolder, executor, StrategyTestSupport.appProperties(), jacocoReportParser);

    @Test
    void esDelTipoCajaBlanca() {
        assertThat(strategy.getType()).isEqualTo(TestType.CAJA_BLANCA);
    }

    @Test
    void devuelveOkCuandoLaCoberturaDeRamasSuperaElUmbral() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class))).thenReturn(new SandboxExecutionResult(
                0, "Tests run: 4, Failures: 0, Errors: 0, Skipped: 0", false, projectDir));
        when(jacocoReportParser.parseBranchCoverage(projectDir))
                .thenReturn(Optional.of(new JacocoReportParser.CoverageResult(1, 9))); // 90%

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.OK);
    }

    @Test
    void devuelveFailedConElPorcentajeCuandoLaCoberturaNoAlcanzaElUmbral() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class))).thenReturn(new SandboxExecutionResult(
                0, "Tests run: 4, Failures: 0, Errors: 0, Skipped: 0", false, projectDir));
        when(jacocoReportParser.parseBranchCoverage(projectDir))
                .thenReturn(Optional.of(new JacocoReportParser.CoverageResult(6, 4))); // 40%

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.FAILED);
        assertThat(outcome.explanation()).contains("40").contains("80%");
    }

    @Test
    void devuelveErrorCuandoNoSeGeneraElReporteDeJacoco() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class))).thenReturn(new SandboxExecutionResult(
                0, "Tests run: 4, Failures: 0, Errors: 0, Skipped: 0", false, projectDir));
        when(jacocoReportParser.parseBranchCoverage(projectDir)).thenReturn(Optional.empty());

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.ERROR);
        assertThat(outcome.explanation()).contains("JaCoCo");
    }
}
