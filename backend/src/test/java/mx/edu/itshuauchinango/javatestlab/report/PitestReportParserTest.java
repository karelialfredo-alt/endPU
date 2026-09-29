package mx.edu.itshuauchinango.javatestlab.report;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.offset;

/**
 * Prueba PitestReportParser contra un mutations.xml con la misma forma que genera PIT de
 * verdad (comillas simples en los atributos incluidas, tal como se capturó corriendo PIT
 * real dentro del sandbox), no un mock.
 */
class PitestReportParserTest {

    private final PitestReportParser parser = new PitestReportParser();

    private void escribirReporte(Path projectDir, String contenidoXml) throws IOException {
        Path destino = projectDir.resolve("target/pit-reports/mutations.xml");
        Files.createDirectories(destino.getParent());
        Files.writeString(destino, contenidoXml);
    }

    private String mutacion(boolean detectada, String estado, int linea) {
        return """
                <mutation detected='%s' status='%s' numberOfTestsRun='1'>
                  <sourceFile>Foo.java</sourceFile>
                  <mutatedClass>sandbox.Foo</mutatedClass>
                  <mutatedMethod>bar</mutatedMethod>
                  <methodDescription>(I)I</methodDescription>
                  <lineNumber>%d</lineNumber>
                  <mutator>org.pitest.mutationtest.engine.gregor.mutators.NegateConditionalsMutator</mutator>
                  <description>negated conditional</description>
                </mutation>
                """.formatted(detectada, estado, linea);
    }

    @Test
    void calculaElMutationScoreYCuentaLosMutantesEliminados(@TempDir Path projectDir) throws IOException {
        String xml = "<mutations>"
                + mutacion(true, "KILLED", 10)
                + mutacion(true, "KILLED", 12)
                + mutacion(false, "SURVIVED", 14)
                + "</mutations>";
        escribirReporte(projectDir, xml);

        var resultado = parser.parse(projectDir);

        assertThat(resultado).isPresent();
        assertThat(resultado.get().total()).isEqualTo(3);
        assertThat(resultado.get().killed()).isEqualTo(2);
        assertThat(resultado.get().scorePercent()).isCloseTo(66.67, offset(0.01));
    }

    @Test
    void listaLosMutantesSobrevivientesConClaseMetodoYLinea(@TempDir Path projectDir) throws IOException {
        String xml = "<mutations>" + mutacion(false, "SURVIVED", 14) + "</mutations>";
        escribirReporte(projectDir, xml);

        var resultado = parser.parse(projectDir);

        assertThat(resultado).isPresent();
        assertThat(resultado.get().mutantesSobrevivientes()).hasSize(1);
        assertThat(resultado.get().mutantesSobrevivientes().get(0))
                .contains("sandbox.Foo").contains("bar").contains("14").contains("SURVIVED")
                .contains("negated conditional");
    }

    @Test
    void limitaAComoMuchoCincoMutantesSobrevivientesEnLaExplicacion(@TempDir Path projectDir) throws IOException {
        String xml = "<mutations>"
                + IntStream.range(0, 7)
                        .mapToObj(i -> mutacion(false, "SURVIVED", i))
                        .collect(Collectors.joining())
                + "</mutations>";
        escribirReporte(projectDir, xml);

        var resultado = parser.parse(projectDir);

        assertThat(resultado).isPresent();
        assertThat(resultado.get().total()).isEqualTo(7);
        assertThat(resultado.get().mutantesSobrevivientes()).hasSize(5);
    }

    @Test
    void devuelveVacioSiElArchivoDeReporteNoExiste(@TempDir Path projectDir) {
        var resultado = parser.parse(projectDir);

        assertThat(resultado).isEmpty();
    }

    @Test
    void devuelveCienPorCientoDeScoreCuandoNoHayMutaciones(@TempDir Path projectDir) throws IOException {
        escribirReporte(projectDir, "<mutations></mutations>");

        var resultado = parser.parse(projectDir);

        assertThat(resultado).isPresent();
        assertThat(resultado.get().total()).isZero();
        assertThat(resultado.get().scorePercent()).isEqualTo(100.0);
    }
}
