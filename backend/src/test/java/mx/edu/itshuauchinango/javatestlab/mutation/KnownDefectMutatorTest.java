package mx.edu.itshuauchinango.javatestlab.mutation;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class KnownDefectMutatorTest {

    private final KnownDefectMutator mutator = new KnownDefectMutator();

    @Test
    void invierteElPrimerOperadorDeComparacion() {
        String codigo = "if (x >= 10) { return true; }";

        var resultado = mutator.mutar(codigo);

        assertThat(resultado.codigoMutado()).contains("x > 10");
        assertThat(resultado.codigoMutado()).doesNotContain(">=");
        assertThat(resultado.descripcion()).contains(">=").contains(">");
    }

    @Test
    void aplicaOffByOneCuandoNoHayOperadoresDeComparacion() {
        String codigo = "int limite = 42; return limite;";

        var resultado = mutator.mutar(codigo);

        assertThat(resultado.codigoMutado()).contains("43");
        assertThat(resultado.codigoMutado()).doesNotContain("42");
    }

    @Test
    void lanzaExcepcionCuandoNoHayNadaMutable() {
        String codigo = "public class Vacio {}";

        assertThatThrownBy(() -> mutator.mutar(codigo))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No se encontró");
    }
}
