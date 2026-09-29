package mx.edu.itshuauchinango.javatestlab.report;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * La constante SALIDA_REAL_CON_FALLAS es una captura literal de la salida real de
 * "mvn -o -B -fae test" corriendo DENTRO del contenedor sandbox (Maven 3.9.9 / Surefire
 * 3.3.1), no un texto inventado. Se agregó tras descubrir, al probar el sandbox con Docker
 * de verdad, que Surefire imprime el encabezado del bloque de fallas como "Failures:"
 * (con el prefijo de log "[ERROR] " de Maven), no como "Failed tests:" tal como asumía la
 * primera versión de este parser.
 */
class MavenOutputParserTest {

    private static final String SALIDA_REAL_CON_FALLAS = """
            [INFO] --- surefire:3.3.1:test (default-test) @ sandbox-run ---
            [INFO] Using auto detected provider org.apache.maven.surefire.junitplatform.JUnitPlatformProvider
            [INFO]
            [INFO] -------------------------------------------------------
            [INFO]  T E S T S
            [INFO] -------------------------------------------------------
            [INFO] Running sandbox.CalculadoraConErrorTest
            [ERROR] Tests run: 3, Failures: 2, Errors: 0, Skipped: 0, Time elapsed: 0.328 s <<< FAILURE! -- in sandbox.CalculadoraConErrorTest
            [ERROR] sandbox.CalculadoraConErrorTest.dividirConDivisorNegativoDeberiaLanzarExcepcion -- Time elapsed: 0.138 s <<< FAILURE!
            org.opentest4j.AssertionFailedError: Expected java.lang.IllegalArgumentException to be thrown, but nothing was thrown.
            \tat org.junit.jupiter.api.AssertionFailureBuilder.build(AssertionFailureBuilder.java:152)

            [ERROR] sandbox.CalculadoraConErrorTest.promedioDeberiaUsarPuntoFlotante -- Time elapsed: 0.014 s <<< FAILURE!
            org.opentest4j.AssertionFailedError: expected: <1.5> but was: <1.0>
            \tat org.junit.jupiter.api.AssertionFailureBuilder.build(AssertionFailureBuilder.java:151)

            [INFO]
            [INFO] Results:
            [INFO]
            [ERROR] Failures:
            [ERROR]   CalculadoraConErrorTest.dividirConDivisorNegativoDeberiaLanzarExcepcion:19 Expected java.lang.IllegalArgumentException to be thrown, but nothing was thrown.
            [ERROR]   CalculadoraConErrorTest.promedioDeberiaUsarPuntoFlotante:13 expected: <1.5> but was: <1.0>
            [INFO]
            [ERROR] Tests run: 3, Failures: 2, Errors: 0, Skipped: 0
            [INFO]
            [INFO] ------------------------------------------------------------------------
            [INFO] BUILD FAILURE
            [INFO] ------------------------------------------------------------------------
            """;

    @Test
    void extraeElResumenAgregadoFinalNoElResumenPorClase() {
        var resumen = MavenOutputParser.extractSummary(SALIDA_REAL_CON_FALLAS);

        assertThat(resumen).isPresent();
        assertThat(resumen.get().run()).isEqualTo(3);
        assertThat(resumen.get().failures()).isEqualTo(2);
        assertThat(resumen.get().allPassed()).isFalse();
    }

    @Test
    void extraeElDetalleDeFallasDesdeElEncabezadoRealFailures() {
        String detalle = MavenOutputParser.extractFailureDetails(SALIDA_REAL_CON_FALLAS);

        assertThat(detalle)
                .contains("Expected java.lang.IllegalArgumentException to be thrown, but nothing was thrown")
                .contains("expected: <1.5> but was: <1.0>")
                .doesNotContain("[ERROR]")
                .doesNotContain("Tests run:");
    }

    @Test
    void devuelveVacioCuandoNoHayBloqueDeFallas() {
        String salidaExitosa = "[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0\n[INFO] BUILD SUCCESS\n";

        assertThat(MavenOutputParser.extractFailureDetails(salidaExitosa)).isEmpty();
    }
}
