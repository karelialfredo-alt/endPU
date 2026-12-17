package mx.edu.itshuauchinango.javatestlab.orchestration;

import mx.edu.itshuauchinango.javatestlab.compilation.CompilationResult;
import mx.edu.itshuauchinango.javatestlab.compilation.JavaCompilationService;
import mx.edu.itshuauchinango.javatestlab.generation.GeneratedTestSuite;
import mx.edu.itshuauchinango.javatestlab.generation.TestGenerationException;
import mx.edu.itshuauchinango.javatestlab.generation.TestGeneratorClient;
import mx.edu.itshuauchinango.javatestlab.strategy.TestStrategy;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestResultResponse;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Prueba el orquestador (compilar → generar → delegar a la Strategy de cada tipo →
 * traducir a fila de informe) con sus tres colaboradores simulados, sin tocar Docker,
 * Maven ni la API de Gemini de verdad.
 */
class TestOrchestrationServiceTest {

    private final JavaCompilationService compilationService = mock(JavaCompilationService.class);
    private final TestGeneratorClient generatorClient = mock(TestGeneratorClient.class);

    private GeneratedTestSuite.GeneratedClass claseGenerada(String nombre) {
        return new GeneratedTestSuite.GeneratedClass(nombre, "package sandbox;\nclass " + nombre + " {}");
    }

    private TestOrchestrationService servicio(List<TestStrategy> strategies) {
        return new TestOrchestrationService(compilationService, generatorClient, strategies);
    }

    /** Crea una Strategy simulada que devuelve siempre el mismo TestOutcome para su tipo. */
    private TestStrategy strategyQueDevuelve(TestType tipo, TestOutcome outcome) {
        TestStrategy strategy = mock(TestStrategy.class);
        when(strategy.getType()).thenReturn(tipo);
        when(strategy.execute(any())).thenReturn(outcome);
        return strategy;
    }

    @BeforeEach
    void compilacionExitosaPorDefecto() {
        when(compilationService.compile(any())).thenReturn(CompilationResult.success("Foo"));
    }

    @Test
    void devuelveFilaDeErrorParaTodosLosTiposSiElCodigoNoCompila() {
        when(compilationService.compile(any())).thenReturn(CompilationResult.failure("error de sintaxis en línea 3"));

        List<TestResultResponse> informe = servicio(List.of())
                .run("codigo roto", List.of("POSITIVA", "LIMITE"));

        assertThat(informe).hasSize(2);
        assertThat(informe).allSatisfy(fila -> {
            assertThat(fila.status()).isEqualTo("ERROR");
            assertThat(fila.explanation()).contains("error de sintaxis en línea 3");
        });
        verify(generatorClient, never()).generate(any(), any(), anyList(), any());
    }

    @Test
    void devuelveFilaDeErrorParaTodosLosTiposSiFallaLaGeneracion() {
        when(generatorClient.generate(any(), any(), anyList(), any()))
                .thenThrow(new TestGenerationException("No hay una clave de Gemini configurada"));

        List<TestResultResponse> informe = servicio(List.of())
                .run("public class Foo {}", List.of("POSITIVA", "LIMITE", "ESTADO"));

        assertThat(informe).hasSize(3);
        assertThat(informe).allSatisfy(fila -> {
            assertThat(fila.status()).isEqualTo("ERROR");
            assertThat(fila.explanation()).contains("No hay una clave de Gemini configurada");
        });
    }

    @Test
    void lanzaIllegalArgumentExceptionParaUnTipoDeUnaPruebaDesconocido() {
        var servicio = servicio(List.of());

        assertThatThrownBy(() -> servicio.run("public class Foo {}", List.of("NO_EXISTE")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("NO_EXISTE");
    }

    @Test
    void parseaLosTiposSinImportarMayusculasNiEspaciosSobrantes() {
        var suite = new GeneratedTestSuite(Map.of(TestType.POSITIVA, claseGenerada("FooTest")));
        when(generatorClient.generate(any(), any(), anyList(), any())).thenReturn(suite);
        TestStrategy strategy = strategyQueDevuelve(TestType.POSITIVA, TestOutcome.ok());

        List<TestResultResponse> informe = servicio(List.of(strategy))
                .run("public class Foo {}", List.of("  positiva  "));

        assertThat(informe).hasSize(1);
        assertThat(informe.get(0).type()).isEqualTo("POSITIVA");
        assertThat(informe.get(0).status()).isEqualTo("OK");
    }

    @Test
    void mapeaElOutcomeOkDeLaStrategyAUnaFilaOk() {
        var suite = new GeneratedTestSuite(Map.of(TestType.POSITIVA, claseGenerada("FooTest")));
        when(generatorClient.generate(any(), any(), anyList(), any())).thenReturn(suite);
        TestStrategy strategy = strategyQueDevuelve(TestType.POSITIVA, TestOutcome.ok());

        List<TestResultResponse> informe = servicio(List.of(strategy)).run("public class Foo {}", List.of("POSITIVA"));

        assertThat(informe).containsExactly(TestResultResponse.ok("POSITIVA"));
    }

    @Test
    void mapeaElOutcomeFailedDeLaStrategyAUnaFilaFailedConLaExplicacion() {
        var suite = new GeneratedTestSuite(Map.of(TestType.LIMITE, claseGenerada("FooTest")));
        when(generatorClient.generate(any(), any(), anyList(), any())).thenReturn(suite);
        TestStrategy strategy = strategyQueDevuelve(TestType.LIMITE,
                TestOutcome.failed("expected: <100> but was: <99>"));

        List<TestResultResponse> informe = servicio(List.of(strategy)).run("public class Foo {}", List.of("LIMITE"));

        assertThat(informe).containsExactly(
                TestResultResponse.failed("LIMITE", "expected: <100> but was: <99>"));
    }

    @Test
    void mapeaElOutcomeErrorDeLaStrategyAUnaFilaErrorConLaExplicacion() {
        var suite = new GeneratedTestSuite(Map.of(TestType.MUTATION, claseGenerada("FooTest")));
        when(generatorClient.generate(any(), any(), anyList(), any())).thenReturn(suite);
        TestStrategy strategy = strategyQueDevuelve(TestType.MUTATION,
                TestOutcome.error("Se agotó el tiempo límite de mutation test (180 s)."));

        List<TestResultResponse> informe = servicio(List.of(strategy)).run("public class Foo {}", List.of("MUTATION"));

        assertThat(informe).containsExactly(
                TestResultResponse.error("MUTATION", "Se agotó el tiempo límite de mutation test (180 s)."));
    }

    @Test
    void devuelveErrorSiNoHayEstrategiaRegistradaParaElTipoSolicitado() {
        var suite = new GeneratedTestSuite(Map.of(TestType.ESTADO, claseGenerada("FooTest")));
        when(generatorClient.generate(any(), any(), anyList(), any())).thenReturn(suite);
        // Ninguna estrategia registrada para ESTADO (lista vacía).

        List<TestResultResponse> informe = servicio(List.of()).run("public class Foo {}", List.of("ESTADO"));

        assertThat(informe).hasSize(1);
        assertThat(informe.get(0).status()).isEqualTo("ERROR");
        assertThat(informe.get(0).explanation()).contains("No hay una estrategia implementada");
    }

    @Test
    void devuelveErrorSiElModeloNoGeneroClaseParaUnTipoSolicitado() {
        // La suite generada no incluye CAJA_GRIS, aunque se pidió.
        var suite = new GeneratedTestSuite(new EnumMap<>(Map.of(TestType.POSITIVA, claseGenerada("FooTest"))));
        when(generatorClient.generate(any(), any(), anyList(), any())).thenReturn(suite);
        TestStrategy strategyPositiva = strategyQueDevuelve(TestType.POSITIVA, TestOutcome.ok());
        TestStrategy strategyCajaGris = mock(TestStrategy.class);
        when(strategyCajaGris.getType()).thenReturn(TestType.CAJA_GRIS);

        List<TestResultResponse> informe = servicio(List.of(strategyPositiva, strategyCajaGris))
                .run("public class Foo {}", List.of("POSITIVA", "CAJA_GRIS"));

        assertThat(informe).hasSize(2);
        assertThat(informe.get(0)).isEqualTo(TestResultResponse.ok("POSITIVA"));
        assertThat(informe.get(1).type()).isEqualTo("CAJA_GRIS");
        assertThat(informe.get(1).status()).isEqualTo("ERROR");
        assertThat(informe.get(1).explanation()).contains("no generó una clase de prueba");
    }

    @Test
    void procesaVariosTiposDeFormaIndependienteConservandoElOrdenSolicitado() {
        var suite = new GeneratedTestSuite(Map.of(
                TestType.POSITIVA, claseGenerada("PositivaTest"),
                TestType.LIMITE, claseGenerada("LimiteTest")));
        when(generatorClient.generate(any(), any(), anyList(), any())).thenReturn(suite);
        TestStrategy positiva = strategyQueDevuelve(TestType.POSITIVA, TestOutcome.ok());
        TestStrategy limite = strategyQueDevuelve(TestType.LIMITE, TestOutcome.failed("no coincide"));

        List<TestResultResponse> informe = servicio(List.of(positiva, limite))
                .run("public class Foo {}", List.of("LIMITE", "POSITIVA"));

        assertThat(informe).extracting(TestResultResponse::type).containsExactly("LIMITE", "POSITIVA");
        assertThat(informe.get(0).status()).isEqualTo("FAILED");
        assertThat(informe.get(1).status()).isEqualTo("OK");
    }

    @Test
    void pasaElNombreDeClaseDetectadoPorLaCompilacionAlGenerador() {
        when(compilationService.compile(any())).thenReturn(CompilationResult.success("Calculadora"));
        var suite = new GeneratedTestSuite(Map.of(TestType.POSITIVA, claseGenerada("CalculadoraTest")));
        when(generatorClient.generate(any(), eq("Calculadora"), anyList(), any())).thenReturn(suite);
        TestStrategy strategy = strategyQueDevuelve(TestType.POSITIVA, TestOutcome.ok());

        servicio(List.of(strategy)).run("public class Calculadora {}", List.of("POSITIVA"));

        verify(generatorClient).generate(
                eq("public class Calculadora {}"),
                eq("Calculadora"),
                eq(List.of(TestType.POSITIVA)),
                any());
    }
}
