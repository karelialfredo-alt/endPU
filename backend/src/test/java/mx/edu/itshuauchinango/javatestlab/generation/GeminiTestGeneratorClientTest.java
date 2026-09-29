package mx.edu.itshuauchinango.javatestlab.generation;

import com.fasterxml.jackson.databind.ObjectMapper;
import mx.edu.itshuauchinango.javatestlab.config.AppProperties;
import mx.edu.itshuauchinango.javatestlab.generation.prompt.TestGenerationPromptBuilder;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Prueba el cliente de generación con Gemini sin tocar la red real, simulando la respuesta
 * de la Generative Language API (generateContent) con MockRestServiceServer.
 */
class GeminiTestGeneratorClientTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private AppProperties appProperties(String apiKey) {
        return new AppProperties(
                new AppProperties.Cors("http://localhost:5173"),
                new AppProperties.Gemini(apiKey, "gemini-3.5-flash-lite", "https://generativelanguage.googleapis.com", 60),
                new AppProperties.Sandbox("java-test-lab-sandbox:latest", "512m", System.getProperty("java.io.tmpdir")),
                new AppProperties.Timeouts(30, 180),
                new AppProperties.Thresholds(80, 70)
        );
    }

    /** Construye el sobre JSON real que envuelve la respuesta de Gemini (ese sí es JSON
     *  válido, generado con un serializador de verdad); el "texto" adentro es el formato
     *  con delimitadores que espera GeneratedTestSuiteParser. */
    private String respuestaGemini(String texto) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "candidates", List.of(Map.of(
                        "content", Map.of("role", "model", "parts", List.of(Map.of("text", texto))),
                        "finishReason", "STOP"))));
    }

    @Test
    void lanzaExcepcionCuandoNoHayClaveConfigurada() {
        var client = new GeminiTestGeneratorClient(
                RestClient.create(), appProperties(""), new TestGenerationPromptBuilder());

        assertThatThrownBy(() -> client.generate("public class Foo {}", "Foo", List.of(TestType.POSITIVA)))
                .isInstanceOf(TestGenerationException.class)
                .hasMessageContaining("GEMINI_API_KEY");
    }

    @Test
    void parseaElBloqueDeDelimitadoresDeLaPrimeraCandidata() throws Exception {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        String texto = """
                <<<TEST tipo="POSITIVA" clase="FooTest">>>
                package sandbox;
                class FooTest {}
                <<<FIN>>>
                """;

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andRespond(withSuccess(respuestaGemini(texto), MediaType.APPLICATION_JSON));

        var client = new GeminiTestGeneratorClient(
                builder.build(), appProperties("clave-de-prueba"), new TestGenerationPromptBuilder());

        GeneratedTestSuite suite = client.generate("public class Foo {}", "Foo", List.of(TestType.POSITIVA));

        assertThat(suite.forType(TestType.POSITIVA).className()).isEqualTo("FooTest");
        assertThat(suite.forType(TestType.POSITIVA).source()).contains("package sandbox;").contains("class FooTest {}");
        server.verify();
    }

    @Test
    void aceptaCodigoConComillasYBackslashesSinNecesidadDeEscapar() throws Exception {
        // Regresión: el formato JSON anterior fallaba con "Unexpected character ('\')..." en
        // código Java real (comillas, backslashes) porque el modelo no lo escapaba bien al
        // escribir JSON "a mano". Con delimitadores el código va tal cual, sin escapar nada.
        //
        // "codigoGenerado" es un literal normal (no text block) y se usa TAL CUAL tanto para
        // construir la respuesta simulada como para la aserción final, para no tener que
        // contar backslashes de escape dos veces por separado (fuente de errores).
        String codigoGenerado =
                "package sandbox;\n\n" +
                "import org.junit.jupiter.api.Test;\n" +
                "import static org.junit.jupiter.api.Assertions.assertEquals;\n\n" +
                "class FooTest {\n" +
                "    @Test\n" +
                "    void ok() {\n" +
                "        String ruta = \"C:\\\\datos\\\\archivo.txt\";\n" +
                "        assertEquals(\"con \\\"comillas\\\"\", \"con \\\"comillas\\\"\");\n" +
                "    }\n" +
                "}";
        String texto = "<<<TEST tipo=\"EXCEPCION\" clase=\"FooTest\">>>\n" + codigoGenerado + "\n<<<FIN>>>\n";

        RestClient.Builder builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andRespond(withSuccess(respuestaGemini(texto), MediaType.APPLICATION_JSON));

        var client = new GeminiTestGeneratorClient(
                builder.build(), appProperties("clave-de-prueba"), new TestGenerationPromptBuilder());

        GeneratedTestSuite suite = client.generate("public class Foo {}", "Foo", List.of(TestType.EXCEPCION));

        assertThat(suite.forType(TestType.EXCEPCION).source()).isEqualTo(codigoGenerado);
    }

    @Test
    void quitaLosBloquesDeCodigoMarkdownSiElModeloLosAgregaPeseALasInstrucciones() throws Exception {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        String texto = """
                <<<TEST tipo="POSITIVA" clase="FooTest">>>
                ```java
                package sandbox;
                class FooTest {}
                ```
                <<<FIN>>>
                """;

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andRespond(withSuccess(respuestaGemini(texto), MediaType.APPLICATION_JSON));

        var client = new GeminiTestGeneratorClient(
                builder.build(), appProperties("clave-de-prueba"), new TestGenerationPromptBuilder());

        GeneratedTestSuite suite = client.generate("public class Foo {}", "Foo", List.of(TestType.POSITIVA));

        assertThat(suite.forType(TestType.POSITIVA).source())
                .doesNotContain("```")
                .contains("package sandbox;");
    }

    @Test
    void lanzaExcepcionSiFaltaLaClaseDeUnTipoSolicitado() throws Exception {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        // El modelo solo devolvió POSITIVA aunque también se pidió LIMITE.
        String texto = """
                <<<TEST tipo="POSITIVA" clase="FooTest">>>
                package sandbox;
                class FooTest {}
                <<<FIN>>>
                """;

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andRespond(withSuccess(respuestaGemini(texto), MediaType.APPLICATION_JSON));

        var client = new GeminiTestGeneratorClient(
                builder.build(), appProperties("clave-de-prueba"), new TestGenerationPromptBuilder());

        assertThatThrownBy(() -> client.generate("public class Foo {}", "Foo", List.of(TestType.POSITIVA, TestType.LIMITE)))
                .isInstanceOf(TestGenerationException.class)
                .hasMessageContaining("Límite");
    }

    @Test
    void lanzaExcepcionSiNoHayCandidatas() throws Exception {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"))
                .andRespond(withSuccess("{\"candidates\": []}", MediaType.APPLICATION_JSON));

        var client = new GeminiTestGeneratorClient(
                builder.build(), appProperties("clave-de-prueba"), new TestGenerationPromptBuilder());

        assertThatThrownBy(() -> client.generate("public class Foo {}", "Foo", List.of(TestType.POSITIVA)))
                .isInstanceOf(TestGenerationException.class)
                .hasMessageContaining("vacía");
    }
}
