package mx.edu.itshuauchinango.javatestlab.strategy;

import mx.edu.itshuauchinango.javatestlab.orchestration.TestOutcome;
import mx.edu.itshuauchinango.javatestlab.sandbox.DockerSandboxExecutor;
import mx.edu.itshuauchinango.javatestlab.sandbox.MavenProjectScaffolder;
import mx.edu.itshuauchinango.javatestlab.sandbox.SandboxExecutionResult;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LimiteTestStrategyTest {

    private final MavenProjectScaffolder scaffolder = mock(MavenProjectScaffolder.class);
    private final DockerSandboxExecutor executor = mock(DockerSandboxExecutor.class);
    private final LimiteTestStrategy strategy =
            new LimiteTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties());

    @Test
    void devuelveOkCuandoTodasLasPruebasPasan() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class))).thenReturn(new SandboxExecutionResult(
                0, "Tests run: 4, Failures: 0, Errors: 0, Skipped: 0", false, projectDir));

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.OK);
    }

    @Test
    void devuelveFailedConDetalleCuandoAlgunCasoFalla() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class))).thenReturn(new SandboxExecutionResult(
                1, """
                Tests run: 4, Failures: 1, Errors: 0, Skipped: 0

                Failed tests:
                  FooTest.testLimiteMaximo:20 expected: <100> but was: <99>
                """, false, projectDir));

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.FAILED);
        assertThat(outcome.explanation()).contains("expected: <100> but was: <99>");
    }

    @Test
    void devuelveErrorCuandoSeAgotaElTiempoLimite() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class)))
                .thenReturn(new SandboxExecutionResult(-1, "", true, projectDir));

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.ERROR);
        assertThat(outcome.explanation()).contains("tiempo límite");
    }

    @Test
    void devuelveElTipoCorrecto() {
        assertThat(strategy.getType()).isEqualTo(mx.edu.itshuauchinango.javatestlab.web.dto.TestType.LIMITE);
    }
}
