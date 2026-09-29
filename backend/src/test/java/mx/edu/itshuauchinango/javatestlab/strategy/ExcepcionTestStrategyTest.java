package mx.edu.itshuauchinango.javatestlab.strategy;

import mx.edu.itshuauchinango.javatestlab.orchestration.TestOutcome;
import mx.edu.itshuauchinango.javatestlab.sandbox.DockerSandboxExecutor;
import mx.edu.itshuauchinango.javatestlab.sandbox.MavenProjectScaffolder;
import mx.edu.itshuauchinango.javatestlab.sandbox.SandboxExecutionResult;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExcepcionTestStrategyTest {

    private final MavenProjectScaffolder scaffolder = mock(MavenProjectScaffolder.class);
    private final DockerSandboxExecutor executor = mock(DockerSandboxExecutor.class);
    private final ExcepcionTestStrategy strategy =
            new ExcepcionTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties());

    @Test
    void esDelTipoExcepcion() {
        assertThat(strategy.getType()).isEqualTo(TestType.EXCEPCION);
    }

    @Test
    void devuelveOkCuandoAssertThrowsDetectaLaExcepcionEsperada() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class))).thenReturn(new SandboxExecutionResult(
                0, "Tests run: 2, Failures: 0, Errors: 0, Skipped: 0", false, projectDir));

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.OK);
    }

    @Test
    void devuelveFailedCuandoNoSeLanzaLaExcepcionEsperada() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class))).thenReturn(new SandboxExecutionResult(
                1, """
                Tests run: 2, Failures: 1, Errors: 0, Skipped: 0

                Failed tests:
                  FooTest.testDivisorCero:15 Expected java.lang.IllegalArgumentException to be thrown, but nothing was thrown.
                """, false, projectDir));

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.FAILED);
        assertThat(outcome.explanation()).contains("to be thrown");
    }
}
