package mx.edu.itshuauchinango.javatestlab.generation;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import mx.edu.itshuauchinango.javatestlab.config.AppProperties;
import mx.edu.itshuauchinango.javatestlab.config.GeminiKeyContext;
import mx.edu.itshuauchinango.javatestlab.generation.prompt.TestGenerationPromptBuilder;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.List;
import java.util.function.Predicate;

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
 *
 * La clave de Gemini se toma primero de la cabecera X-Gemini-Key de la petición actual
 * (ver GeminiKeyFilter y GeminiKeyContext) y, si no llegó, de GEMINI_API_KEY en el servidor.
 */
@Service
public class GeminiTestGeneratorClient implements TestGeneratorClient {

    private static final int MAX_ATTEMPTS = 4;
    private static final long INITIAL_DELAY_MS = 2_000L;
    private static final long MAX_DELAY_MS = 15_000L;

    private static final Predicate<Exception> ES_ERROR_TRANSITORIO = ex -> {
        Throwable actual = ex;
        while (actual != null) {
            if (actual instanceof RestClientResponseException responseEx) {
                int status = responseEx.getStatusCode().value();
                if (status == 429 || status == 500 || status == 502 || status == 503 || status == 504) {
                    return true;
                }
            }
            if (actual instanceof ResourceAccessException
                    || actual instanceof HttpConnectTimeoutException
                    || actual instanceof HttpTimeoutException) {
                return true;
            }
            String mensaje = actual.getMessage();
            if (mensaje != null && (mensaje.contains("503")
                    || mensaje.contains("UNAVAILABLE")
                    || mensaje.contains("429")
                    || mensaje.contains("502")
                    || mensaje.contains("504")
                    || mensaje.contains("timed out")
                    || mensaje.contains("Connection reset"))) {
                return true;
            }
            actual = actual.getCause();
        }
        return false;
    };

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
        return generate(userCode, userClassName, requestedTypes, null);
    }

    @Override
    public GeneratedTestSuite generate(String userCode,
                                         String userClassName,
                                         List<TestType> requestedTypes,
                                         String adaptiveContext) {
        String clave = GeminiKeyContext.get();
        if (clave == null || clave.isBlank()) {
            clave = appProperties.gemini().apiKey();
        }
        if (clave == null || clave.isBlank()) {
            throw new TestGenerationException(
                    "No hay una clave de Gemini configurada. Agrega la tuya en Configuración " +
                            "(o define GEMINI_API_KEY en el servidor). No es posible generar las pruebas.");
        }
        final String claveFinal = clave;

        String userPrompt = (adaptiveContext == null || adaptiveContext.isBlank())
                ? promptBuilder.buildUserPrompt(userCode, userClassName, requestedTypes)
                : promptBuilder.buildUserPrompt(userCode, userClassName, requestedTypes, adaptiveContext);

        var request = new GenerateContentRequest(
                new Content(null, List.of(new Part(promptBuilder.buildSystemPrompt()))),
                List.of(new Content("user", List.of(new Part(userPrompt)))),
                new GenerationConfig(0.2)
        );

        GenerateContentResponse response;
        try {
            response = GeminiRetryHelper.executeWithBackoff(
                    () -> geminiRestClient.post()
                            .uri("/v1beta/models/{model}:generateContent", appProperties.gemini().model())
                            .header("x-goog-api-key", claveFinal)
                            .body(request)
                            .retrieve()
                            .body(GenerateContentResponse.class),
                    ES_ERROR_TRANSITORIO,
                    MAX_ATTEMPTS,
                    INITIAL_DELAY_MS,
                    MAX_DELAY_MS
            );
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
        return contenido.parts().stream()
                .map(Part::text)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.joining());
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
