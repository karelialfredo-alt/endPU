package mx.edu.itshuauchinango.javatestlab;

import mx.edu.itshuauchinango.javatestlab.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Punto de entrada de la aplicación Java Test Lab.
 *
 * Esta aplicación recibe fragmentos de código Java, genera pruebas unitarias con la API
 * de Gemini según los tipos seleccionados y las ejecuta realmente dentro de contenedores
 * Docker aislados, devolviendo un informe basado en la ejecución (no en la opinión del
 * modelo de lenguaje).
 */
@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class JavaTestLabApplication {

    public static void main(String[] args) {
        SpringApplication.run(JavaTestLabApplication.class, args);
    }
}
