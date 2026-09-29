package mx.edu.itshuauchinango.javatestlab.report;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.offset;

/**
 * Prueba JacocoReportParser contra un jacoco.xml real (con la misma forma que genera el
 * plugin de verdad, DOCTYPE incluido), no un mock, para validar que de verdad sabe
 * distinguir el contador de ramas AGREGADO del reporte (hijo directo de &lt;report&gt;) de
 * los contadores anidados por paquete/clase.
 */
class JacocoReportParserTest {

    private final JacocoReportParser parser = new JacocoReportParser();

    private void escribirReporte(Path projectDir, String contenidoXml) throws IOException {
        Path destino = projectDir.resolve("target/site/jacoco/jacoco.xml");
        Files.createDirectories(destino.getParent());
        Files.writeString(destino, contenidoXml);
    }

    @Test
    void extraeElContadorDeRamasAgregadoDelReporteNoElDeClaseOPaquete(@TempDir Path projectDir) throws IOException {
        // Los contadores anidados en <package>/<class> dicen 1/1 a propósito, para
        // comprobar que el parser NO los confunde con el del <report> (3/5).
        escribirReporte(projectDir, """
                <?xml version="1.0" encoding="UTF-8" standalone="no"?>
                <!DOCTYPE report PUBLIC "-//JACOCO//DTD Report 1.1//EN" "report.dtd">
                <report name="sandbox-run">
                  <package name="sandbox">
                    <class name="sandbox/Foo">
                      <counter type="BRANCH" missed="1" covered="1"/>
                    </class>
                    <counter type="BRANCH" missed="1" covered="1"/>
                  </package>
                  <counter type="INSTRUCTION" missed="10" covered="20"/>
                  <counter type="BRANCH" missed="3" covered="5"/>
                  <counter type="LINE" missed="4" covered="8"/>
                </report>
                """);

        var resultado = parser.parseBranchCoverage(projectDir);

        assertThat(resultado).isPresent();
        assertThat(resultado.get().missed()).isEqualTo(3);
        assertThat(resultado.get().covered()).isEqualTo(5);
        assertThat(resultado.get().percent()).isCloseTo(62.5, offset(0.01));
    }

    @Test
    void devuelveVacioSiElArchivoDeReporteNoExiste(@TempDir Path projectDir) {
        var resultado = parser.parseBranchCoverage(projectDir);

        assertThat(resultado).isEmpty();
    }

    @Test
    void devuelveCienPorCientoSiLaClaseNoTieneRamas(@TempDir Path projectDir) throws IOException {
        // Una clase sin condicionales: JaCoCo no emite ningún <counter type="BRANCH">.
        escribirReporte(projectDir, """
                <?xml version="1.0" encoding="UTF-8" standalone="no"?>
                <!DOCTYPE report PUBLIC "-//JACOCO//DTD Report 1.1//EN" "report.dtd">
                <report name="sandbox-run">
                  <counter type="INSTRUCTION" missed="0" covered="5"/>
                  <counter type="LINE" missed="0" covered="2"/>
                </report>
                """);

        var resultado = parser.parseBranchCoverage(projectDir);

        assertThat(resultado).isPresent();
        assertThat(resultado.get().total()).isZero();
        assertThat(resultado.get().percent()).isEqualTo(100.0);
    }

    @Test
    void devuelveVacioSiElArchivoNoEsXmlValido(@TempDir Path projectDir) throws IOException {
        escribirReporte(projectDir, "esto no es XML");

        var resultado = parser.parseBranchCoverage(projectDir);

        assertThat(resultado).isEmpty();
    }
}
