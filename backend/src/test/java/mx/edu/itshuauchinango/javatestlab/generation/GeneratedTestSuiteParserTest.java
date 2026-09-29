package mx.edu.itshuauchinango.javatestlab.generation;

import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Prueba directamente el parser del formato con delimitadores
 * ({@code <<<TEST tipo="..." clase="...">>> ...código... <<<FIN>>>}) que usa Gemini, sin
 * pasar por el cliente HTTP. Complementa GeminiTestGeneratorClientTest (que prueba el flujo
 * completo) con los casos borde del parseo en sí.
 */
class GeneratedTestSuiteParserTest {

    @Test
    void parseaUnSoloBloqueCorrectamente() {
        String texto = """
                <<<TEST tipo="POSITIVA" clase="FooTest">>>
                package sandbox;
                class FooTest {}
                <<<FIN>>>
                """;

        GeneratedTestSuite suite = GeneratedTestSuiteParser.parse(texto, List.of(TestType.POSITIVA));

        assertThat(suite.forType(TestType.POSITIVA).className()).isEqualTo("FooTest");
        assertThat(suite.forType(TestType.POSITIVA).source()).isEqualTo("package sandbox;\nclass FooTest {}");
    }

    @Test
    void parseaVariosBloquesUnoTrasOtro() {
        String texto = """
                <<<TEST tipo="POSITIVA" clase="PositivaTest">>>
                package sandbox;
                class PositivaTest {}
                <<<FIN>>>
                <<<TEST tipo="LIMITE" clase="LimiteTest">>>
                package sandbox;
                class LimiteTest {}
                <<<FIN>>>
                """;

        GeneratedTestSuite suite = GeneratedTestSuiteParser.parse(texto, List.of(TestType.POSITIVA, TestType.LIMITE));

        assertThat(suite.forType(TestType.POSITIVA).className()).isEqualTo("PositivaTest");
        assertThat(suite.forType(TestType.LIMITE).className()).isEqualTo("LimiteTest");
    }

    @Test
    void ignoraUnIdentificadorDeTipoQueNoReconoce() {
        String texto = """
                <<<TEST tipo="TIPO_INVENTADO" clase="RaroTest">>>
                package sandbox;
                class RaroTest {}
                <<<FIN>>>
                <<<TEST tipo="POSITIVA" clase="FooTest">>>
                package sandbox;
                class FooTest {}
                <<<FIN>>>
                """;

        GeneratedTestSuite suite = GeneratedTestSuiteParser.parse(texto, List.of(TestType.POSITIVA));

        assertThat(suite.forType(TestType.POSITIVA)).isNotNull();
    }

    @Test
    void lanzaExcepcionSiFaltaElBloqueDeUnTipoSolicitado() {
        String texto = """
                <<<TEST tipo="POSITIVA" clase="FooTest">>>
                package sandbox;
                class FooTest {}
                <<<FIN>>>
                """;

        assertThatThrownBy(() -> GeneratedTestSuiteParser.parse(texto, List.of(TestType.POSITIVA, TestType.ESTADO)))
                .isInstanceOf(TestGenerationException.class)
                .hasMessageContaining("Estado");
    }

    @Test
    void lanzaExcepcionSiElBloqueTraeElCodigoVacio() {
        String texto = """
                <<<TEST tipo="POSITIVA" clase="FooTest">>>

                <<<FIN>>>
                """;

        assertThatThrownBy(() -> GeneratedTestSuiteParser.parse(texto, List.of(TestType.POSITIVA)))
                .isInstanceOf(TestGenerationException.class)
                .hasMessageContaining("incompleta");
    }

    @Test
    void quitaLasCercasDeCodigoMarkdownSiElModeloLasAgrega() {
        String texto = """
                <<<TEST tipo="POSITIVA" clase="FooTest">>>
                ```java
                package sandbox;
                class FooTest {}
                ```
                <<<FIN>>>
                """;

        GeneratedTestSuite suite = GeneratedTestSuiteParser.parse(texto, List.of(TestType.POSITIVA));

        assertThat(suite.forType(TestType.POSITIVA).source())
                .doesNotContain("```")
                .isEqualTo("package sandbox;\nclass FooTest {}");
    }

    @Test
    void devuelveVacioYNoRevientaSiElTextoNoTraeNingunBloque() {
        assertThatThrownBy(() -> GeneratedTestSuiteParser.parse("esto no es el formato esperado", List.of(TestType.POSITIVA)))
                .isInstanceOf(TestGenerationException.class)
                .hasMessageContaining("Positiva");
    }
}
