package mx.edu.itshuauchinango.javatestlab.strategy;

import mx.edu.itshuauchinango.javatestlab.orchestration.TestOutcome;
import mx.edu.itshuauchinango.javatestlab.report.PitestReportParser;
import mx.edu.itshuauchinango.javatestlab.sandbox.DockerSandboxExecutor;
import mx.edu.itshuauchinango.javatestlab.sandbox.MavenProjectScaffolder;
import mx.edu.itshuauchinango.javatestlab.sandbox.SandboxExecutionResult;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MutationTestStrategyTest {

    private final MavenProjectScaffolder scaffolder = mock(MavenProjectScaffolder.class);
    private final DockerSandboxExecutor executor = mock(DockerSandboxExecutor.class);
    private final PitestReportParser pitestReportParser = mock(PitestReportParser.class);
    // Umbral por defecto en StrategyTestSupport: 70% de mutation score.
    private final MutationTestStrategy strategy = new MutationTestStrategy(
            scaffolder, executor, StrategyTestSupport.appProperties(), pitestReportParser);

    @Test
    void esDelTipoMutation() {
        assertThat(strategy.getType()).isEqualTo(TestType.MUTATION);
    }

    @Test
    void usaElTimeoutDeMutationEnVezDelTimeoutPorDefecto() {
        assertThat(strategy.timeout()).isEqualTo(StrategyTestSupport.appProperties().timeouts().mutationTimeout());
    }

    @Test
    void devuelveOkCuandoElMutationScoreSuperaElUmbral() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class)))
                .thenReturn(new SandboxExecutionResult(0, "BUILD SUCCESS", false, projectDir));
        when(pitestReportParser.parse(projectDir))
                .thenReturn(Optional.of(new PitestReportParser.MutationResult(10, 8, List.of())));

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.OK);
    }

    @Test
    void devuelveFailedConMutantesSobrevivientesCuandoElScoreNoAlcanzaElUmbral() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class)))
                .thenReturn(new SandboxExecutionResult(0, "BUILD SUCCESS", false, projectDir));
        when(pitestReportParser.parse(projectDir)).thenReturn(Optional.of(new PitestReportParser.MutationResult(
                10, 3, List.of("sandbox.Foo.identidad:5 [SURVIVED] Negated conditional"))));

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.FAILED);
        assertThat(outcome.explanation()).contains("30").contains("70%").contains("Negated conditional");
    }

    @Test
    void devuelveErrorCuandoSeAgotaElTiempoLimiteDeMutation() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class)))
                .thenReturn(new SandboxExecutionResult(-1, "", true, projectDir));

        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.ERROR);
        assertThat(outcome.explanation()).contains("mutation test");
    }
}
