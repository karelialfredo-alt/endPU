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

class PositivaTestStrategyTest {

    private final MavenProjectScaffolder scaffolder = mock(MavenProjectScaffolder.class);
    private final DockerSandboxExecutor executor = mock(DockerSandboxExecutor.class);
    private final PositivaTestStrategy strategy =
            new PositivaTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties());

    @Test
    void esDelTipoPositiva() {
        assertThat(strategy.getType()).isEqualTo(TestType.POSITIVA);
    }

    @Test
    void devuelveOkCuandoLasEntradasValidasProducenElResultadoCorrecto() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class))).thenReturn(new SandboxExecutionResult(
                0, "Tests run: 3, Failures: 0, Errors: 0, Skipped: 0", false, projectDir));

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.OK);
        assertThat(outcome.explanation()).isEmpty();
    }

    @Test
    void limpiaElProyectoTemporalAunCuandoLaEjecucionFalla() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class))).thenReturn(new SandboxExecutionResult(
                1, "Tests run: 1, Failures: 1, Errors: 0, Skipped: 0", false, projectDir));

        strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        org.mockito.Mockito.verify(scaffolder).limpiar(projectDir);
    }
}
