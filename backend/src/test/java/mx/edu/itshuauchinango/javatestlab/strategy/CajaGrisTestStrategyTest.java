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

class CajaGrisTestStrategyTest {

    private final MavenProjectScaffolder scaffolder = mock(MavenProjectScaffolder.class);
    private final DockerSandboxExecutor executor = mock(DockerSandboxExecutor.class);
    private final CajaGrisTestStrategy strategy =
            new CajaGrisTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties());

    @Test
    void esDelTipoCajaGris() {
        assertThat(strategy.getType()).isEqualTo(TestType.CAJA_GRIS);
    }

    @Test
    void devuelveFailedConElDetalleDeSurefireCuandoFallaUnCaso() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class))).thenReturn(new SandboxExecutionResult(
                1, """
                Tests run: 2, Failures: 0, Errors: 1, Skipped: 0

                Tests in error:
                  FooTest.testConstructorNulo:8 » NullPointerException
                """, false, projectDir));

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.FAILED);
        assertThat(outcome.explanation()).contains("NullPointerException");
    }
}
