package mx.edu.itshuauchinango.javatestlab.strategy;

import mx.edu.itshuauchinango.javatestlab.mutation.KnownDefectMutator;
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

class FalsoPositivoTestStrategyTest {

    private final MavenProjectScaffolder scaffolder = mock(MavenProjectScaffolder.class);
    private final DockerSandboxExecutor executor = mock(DockerSandboxExecutor.class);
    private final KnownDefectMutator mutator = mock(KnownDefectMutator.class);
    private final FalsoPositivoTestStrategy strategy = new FalsoPositivoTestStrategy(
            scaffolder, executor, StrategyTestSupport.appProperties(), mutator);

    private static final SandboxExecutionResult BASELINE_OK = new SandboxExecutionResult(
            0, "Tests run: 2, Failures: 0, Errors: 0, Skipped: 0", false, StrategyTestSupport.directorioFalso());

    @Test
    void esDelTipoFalsoPositivo() {
        assertThat(strategy.getType()).isEqualTo(TestType.FALSO_POSITIVO);
    }

    @Test
    void devuelveOkCuandoElDefectoConocidoEsDetectado() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(mutator.mutar(any())).thenReturn(new KnownDefectMutator.ResultadoMutacion(
                "public class Foo { public int identidad(int x) { return x + 1; } }", "Se alteró el literal 1"));

        SandboxExecutionResult conDefectoDetectado = new SandboxExecutionResult(1, """
                Tests run: 2, Failures: 1, Errors: 0, Skipped: 0

                Failed tests:
                  FooTest.testIdentidad:10 expected: <5> but was: <6>
                """, false, projectDir);

        when(executor.run(any(), anyList(), any(Duration.class)))
                .thenReturn(BASELINE_OK, conDefectoDetectado);

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.OK);
    }

    @Test
    void devuelveFailedCuandoLasPruebasSiguenPasandoConElDefecto() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(mutator.mutar(any())).thenReturn(new KnownDefectMutator.ResultadoMutacion(
                "public class Foo { public int identidad(int x) { return x; } }", "Se invirtió un operador"));

        SandboxExecutionResult conDefectoNoDetectado = new SandboxExecutionResult(
                0, "Tests run: 2, Failures: 0, Errors: 0, Skipped: 0", false, projectDir);

        when(executor.run(any(), anyList(), any(Duration.class)))
                .thenReturn(BASELINE_OK, conDefectoNoDetectado);

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.FAILED);
        assertThat(outcome.explanation()).contains("siguieron pasando");
    }

    @Test
    void devuelveErrorCuandoLaPruebaNoPasaNiSiquieraContraElCodigoOriginal() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);

        SandboxExecutionResult baselineFalla = new SandboxExecutionResult(1, """
                Tests run: 2, Failures: 1, Errors: 0, Skipped: 0

                Failed tests:
                  FooTest.testIdentidad:10 expected: <5> but was: <4>
                """, false, projectDir);

        when(executor.run(any(), anyList(), any(Duration.class))).thenReturn(baselineFalla);

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.ERROR);
        assertThat(outcome.explanation()).contains("código original");
    }
}
