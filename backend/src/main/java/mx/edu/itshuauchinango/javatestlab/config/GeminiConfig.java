package mx.edu.itshuauchinango.javatestlab.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * Cliente HTTP dedicado a la API de Google Gemini (Generative Language API). La clave se
 * lee siempre desde la variable de entorno GEMINI_API_KEY (nunca queda escrita en el código
 * fuente ni en application.yml). Se obtiene gratis en Google AI Studio
 * (aistudio.google.com/apikey), independiente de cualquier cuenta de Google Workspace/Gemini
 * de pago para usuarios finales.
 */
@Configuration
public class GeminiConfig {

    @Bean
    public RestClient geminiRestClient(AppProperties appProperties) {
        var httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        var requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(appProperties.gemini().timeout());

        String apiKey = appProperties.gemini().apiKey();
        if (apiKey == null || apiKey.isBlank()) {
            // No se lanza una excepción aquí a propósito: preferimos que la aplicación
            // arranque igual (útil para pruebas que no necesitan llamar a Gemini) y que
            // el error explícito aparezca solo cuando realmente se intente generar pruebas.
            apiKey = "";
        }

        return RestClient.builder()
                .baseUrl(appProperties.gemini().baseUrl())
                .requestFactory(requestFactory)
                .defaultHeader("x-goog-api-key", apiKey)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }
}
