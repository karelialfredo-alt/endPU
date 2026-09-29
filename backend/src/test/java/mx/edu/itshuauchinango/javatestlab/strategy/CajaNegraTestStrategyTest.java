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

class CajaNegraTestStrategyTest {

    private final MavenProjectScaffolder scaffolder = mock(MavenProjectScaffolder.class);
    private final DockerSandboxExecutor executor = mock(DockerSandboxExecutor.class);
    private final CajaNegraTestStrategy strategy =
            new CajaNegraTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties());

    @Test
    void esDelTipoCajaNegra() {
        assertThat(strategy.getType()).isEqualTo(TestType.CAJA_NEGRA);
    }

    @Test
    void devuelveOkCuandoLasParticionesDeEquivalenciaPasan() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class))).thenReturn(new SandboxExecutionResult(
                0, "Tests run: 3, Failures: 0, Errors: 0, Skipped: 0", false, projectDir));

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.OK);
    }

    @Test
    void devuelveErrorCuandoLaPruebaGeneradaNoCompila() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class))).thenReturn(new SandboxExecutionResult(
                1, "[ERROR] cannot find symbol\n[ERROR] BUILD FAILURE", false, projectDir));

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.ERROR);
        assertThat(outcome.explanation()).contains("cannot find symbol");
    }
}
