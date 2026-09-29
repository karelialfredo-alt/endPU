package mx.edu.itshuauchinango.javatestlab.generation;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import mx.edu.itshuauchinango.javatestlab.config.AppProperties;
import mx.edu.itshuauchinango.javatestlab.generation.prompt.TestGenerationPromptBuilder;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Genera, en UNA sola llamada a la API de Google Gemini (Generative Language API, endpoint
 * {@code generateContent}), las clases de prueba JUnit 5 para todos los tipos seleccionados.
 *
 * La respuesta se pide como TEXTO LIBRE, no como JSON: pedirle al modelo que devuelva el
 * código fuente como valor de un campo JSON resultó frágil en la práctica (un LLM
 * "escribiendo JSON a mano" comete errores de escape con comillas/backslashes/saltos de
 * línea de código Java real, produciendo JSON inválido). En su lugar, el prompt le pide un
 * formato con delimitadores simples ({@code <<<TEST tipo="..." clase="...">>> ... <<<FIN>>>})
 * donde el código va tal cual, sin escapar nada (ver GeneratedTestSuiteParser).
 *
 * Importante: esta clase solo obtiene el TEXTO de las pruebas. El resultado real del
 * informe (OK/FAILED/ERROR) nunca sale de aquí ni de la "opinión" del modelo: sale de
 * compilar y ejecutar de verdad esas clases (ver paquete sandbox y strategy).
 */
@Service
public class GeminiTestGeneratorClient implements TestGeneratorClient {

    private final RestClient geminiRestClient;
    private final AppProperties appProperties;
    private final TestGenerationPromptBuilder promptBuilder;

    public GeminiTestGeneratorClient(RestClient geminiRestClient,
                                      AppProperties appProperties,
                                      TestGenerationPromptBuilder promptBuilder) {
        this.geminiRestClient = geminiRestClient;
        this.appProperties = appProperties;
        this.promptBuilder = promptBuilder;
    }

    @Override
    public GeneratedTestSuite generate(String userCode, String userClassName, List<TestType> requestedTypes) {
        if (appProperties.gemini().apiKey() == null || appProperties.gemini().apiKey().isBlank()) {
            throw new TestGenerationException(
                    "No hay una clave de Gemini configurada (variable de entorno GEMINI_API_KEY). " +
                            "No es posible generar las pruebas.");
        }

        var request = new GenerateContentRequest(
                new Content(null, List.of(new Part(promptBuilder.buildSystemPrompt()))),
                List.of(new Content("user", List.of(
                        new Part(promptBuilder.buildUserPrompt(userCode, userClassName, requestedTypes))))),
                new GenerationConfig(0.2)
        );

        GenerateContentResponse response;
        try {
            response = geminiRestClient.post()
                    .uri("/v1beta/models/{model}:generateContent", appProperties.gemini().model())
                    .body(request)
                    .retrieve()
                    .body(GenerateContentResponse.class);
        } catch (Exception e) {
            throw new TestGenerationException("Falló la llamada a la API de Gemini: " + e.getMessage(), e);
        }

        String texto = extraerTexto(response);
        if (texto == null || texto.isBlank()) {
            throw new TestGenerationException("Gemini devolvió una respuesta vacía.");
        }

        return GeneratedTestSuiteParser.parse(texto, requestedTypes);
    }

    private String extraerTexto(GenerateContentResponse response) {
        if (response == null || response.candidates() == null || response.candidates().isEmpty()) {
            return null;
        }
        Content contenido = response.candidates().get(0).content();
        if (contenido == null || contenido.parts() == null || contenido.parts().isEmpty()) {
            return null;
        }
        return contenido.parts().get(0).text();
    }

    // ---- DTOs de transporte para la Generative Language API de Gemini ----

    private record GenerateContentRequest(Content system_instruction, List<Content> contents,
                                            GenerationConfig generationConfig) {
    }

    private record Content(String role, List<Part> parts) {
    }

    private record Part(String text) {
    }

    private record GenerationConfig(double temperature) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GenerateContentResponse(List<Candidate> candidates) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Candidate(Content content) {
    }
}
