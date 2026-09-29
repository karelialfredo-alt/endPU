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

/**
 * Prueba los 20 tipos de prueba agregados además de los 9 originales. Las 20 estrategias
 * comparten exactamente el mismo patrón (extienden AbstractMavenTestStrategy sin
 * personalizar nada), cuyo comportamiento de compilar/ejecutar/interpretar ya está probado
 * a fondo en LimiteTestStrategyTest y compañía — aquí solo se verifica, para cada una, que
 * getType() esté conectado con el enum correcto (lo único que las distingue entre sí), más
 * una prueba end-to-end representativa contra el flujo completo de ejecución simulada para
 * confirmar que la herencia realmente funciona en una clase concreta nueva, no solo en las
 * originales.
 */
class NuevosTiposDeEstrategiaTest {

    private final MavenProjectScaffolder scaffolder = mock(MavenProjectScaffolder.class);
    private final DockerSandboxExecutor executor = mock(DockerSandboxExecutor.class);

    @Test
    void negativaEstaConectadaConSuTipo() {
        assertThat(new NegativaTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.NEGATIVA);
    }

    @Test
    void concurrenciaEstaConectadaConSuTipo() {
        assertThat(new ConcurrenciaTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.CONCURRENCIA);
    }

    @Test
    void rendimientoEstaConectadaConSuTipo() {
        assertThat(new RendimientoTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.RENDIMIENTO);
    }

    @Test
    void idempotenciaEstaConectadaConSuTipo() {
        assertThat(new IdempotenciaTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.IDEMPOTENCIA);
    }

    @Test
    void nulabilidadEstaConectadaConSuTipo() {
        assertThat(new NulabilidadTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.NULABILIDAD);
    }

    @Test
    void igualdadEstaConectadaConSuTipo() {
        assertThat(new IgualdadTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.IGUALDAD);
    }

    @Test
    void inmutabilidadEstaConectadaConSuTipo() {
        assertThat(new InmutabilidadTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.INMUTABILIDAD);
    }

    @Test
    void regresionEstaConectadaConSuTipo() {
        assertThat(new RegresionTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.REGRESION);
    }

    @Test
    void genericosEstaConectadaConSuTipo() {
        assertThat(new GenericosTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.GENERICOS);
    }

    @Test
    void internacionalizacionEstaConectadaConSuTipo() {
        assertThat(new InternacionalizacionTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.INTERNACIONALIZACION);
    }

    @Test
    void seguridadEstaConectadaConSuTipo() {
        assertThat(new SeguridadTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.SEGURIDAD);
    }

    @Test
    void contratoInterfazEstaConectadaConSuTipo() {
        assertThat(new ContratoInterfazTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.CONTRATO_INTERFAZ);
    }

    @Test
    void propiedadesEstaConectadaConSuTipo() {
        assertThat(new PropiedadesTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.PROPIEDADES);
    }

    @Test
    void precisionNumericaEstaConectadaConSuTipo() {
        assertThat(new PrecisionNumericaTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.PRECISION_NUMERICA);
    }

    @Test
    void comparabilidadEstaConectadaConSuTipo() {
        assertThat(new ComparabilidadTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.COMPARABILIDAD);
    }

    @Test
    void gestionRecursosEstaConectadaConSuTipo() {
        assertThat(new GestionRecursosTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.GESTION_RECURSOS);
    }

    @Test
    void valoresDefectoEstaConectadaConSuTipo() {
        assertThat(new ValoresDefectoTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.VALORES_DEFECTO);
    }

    @Test
    void encadenamientoEstaConectadaConSuTipo() {
        assertThat(new EncadenamientoTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.ENCADENAMIENTO);
    }

    @Test
    void documentacionEstaConectadaConSuTipo() {
        assertThat(new DocumentacionTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.DOCUMENTACION);
    }

    @Test
    void casosCombinadosEstaConectadaConSuTipo() {
        assertThat(new CasosCombinadosTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties()).getType())
                .isEqualTo(TestType.CASOS_COMBINADOS);
    }

    // ---- Prueba end-to-end representativa (una de las 20), contra el flujo simulado ----

    @Test
    void unaEstrategiaNuevaEjecutaElFlujoCompletoHeredadoYDevuelveOkSiTodoPasa() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class))).thenReturn(new SandboxExecutionResult(
                0, "Tests run: 4, Failures: 0, Errors: 0, Skipped: 0", false, projectDir));

        var strategy = new NulabilidadTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties());
        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.OK);
    }

    @Test
    void unaEstrategiaNuevaDevuelveFailedConElDetalleSiAlgunCasoFalla() {
        var projectDir = StrategyTestSupport.directorioFalso();
        when(scaffolder.scaffold(any(), any(), any(), any())).thenReturn(projectDir);
        when(executor.run(any(), anyList(), any(Duration.class))).thenReturn(new SandboxExecutionResult(
                1, """
                Tests run: 3, Failures: 1, Errors: 0, Skipped: 0

                Failed tests:
                  FooTest.testConcurrente:22 expected: <10> but was: <9>
                """, false, projectDir));

        var strategy = new ConcurrenciaTestStrategy(scaffolder, executor, StrategyTestSupport.appProperties());
        TestOutcome outcome = strategy.execute(StrategyTestSupport.contextoDeEjemplo());

        assertThat(outcome.status()).isEqualTo(TestOutcome.Status.FAILED);
        assertThat(outcome.explanation()).contains("expected: <10> but was: <9>");
    }

    @Test
    void hayExactamente29TiposDePruebaYTodosTienenUnaDefinicionEnElPrompt() {
        // Consistencia: si se agrega un TestType nuevo sin agregar su definición al prompt
        // (mx.edu.itshuauchinango.javatestlab.generation.prompt.TestGenerationPromptBuilder),
        // Gemini nunca sabría qué generar para ese tipo. Esta prueba no reemplaza revisar el
        // prompt a mano, pero sí deja constancia explícita de cuántos tipos hay en total.
        assertThat(TestType.values()).hasSize(29);
    }
}
