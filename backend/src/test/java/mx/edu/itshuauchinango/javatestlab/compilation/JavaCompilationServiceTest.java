package mx.edu.itshuauchinango.javatestlab.compilation;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JavaCompilationServiceTest {

    private final JavaCompilationService service = new JavaCompilationService();

    @Test
    void compilaCorrectamenteUnaClaseValida() {
        String codigo = """
                public class Sumador {
                    public int sumar(int a, int b) {
                        return a + b;
                    }
                }
                """;

        CompilationResult resultado = service.compile(codigo);

        assertThat(resultado.success()).isTrue();
        assertThat(resultado.className()).isEqualTo("Sumador");
        assertThat(resultado.diagnosticsText()).isEmpty();
    }

    @Test
    void reportaErrorLegibleCuandoElCodigoNoCompila() {
        String codigoConError = """
                public class Roto {
                    public int sumar(int a, int b) {
                        return a + b // falta punto y coma
                    }
                }
                """;

        CompilationResult resultado = service.compile(codigoConError);

        assertThat(resultado.success()).isFalse();
        assertThat(resultado.className()).isNull();
        assertThat(resultado.diagnosticsText()).isNotBlank();
    }

    @Test
    void reportaErrorCuandoNoHayNingunaDeclaracionDeTipo() {
        String codigo = "int x = 5;";

        CompilationResult resultado = service.compile(codigo);

        assertThat(resultado.success()).isFalse();
        assertThat(resultado.diagnosticsText())
                .contains("No se encontró ninguna declaración de clase");
    }
}
