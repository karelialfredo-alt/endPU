package mx.edu.itshuauchinango.javatestlab.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Propiedades de configuración de la aplicación, mapeadas desde el prefijo "app" en
 * application.yml (que a su vez lee variables de entorno). Centralizar esto en un único
 * record evita repartir @Value sueltos por todo el código y hace explícitos los valores
 * por defecto de cada requisito del enunciado (umbrales y tiempos límite configurables).
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Cors cors,
        Gemini gemini,
        Sandbox sandbox,
        Timeouts timeouts,
        Thresholds thresholds
) {

    public record Cors(String allowedOrigin) {
    }

    public record Gemini(String apiKey, String model, String baseUrl, int timeoutSeconds) {
        public Duration timeout() {
            return Duration.ofSeconds(timeoutSeconds);
        }
    }

    public record Sandbox(String dockerImage, String memoryLimit, String workDir) {
    }

    public record Timeouts(int defaultSeconds, int mutationSeconds) {
        public Duration defaultTimeout() {
            return Duration.ofSeconds(defaultSeconds);
        }

        public Duration mutationTimeout() {
            return Duration.ofSeconds(mutationSeconds);
        }
    }

    public record Thresholds(int branchCoveragePercent, int mutationScorePercent) {
    }
}
