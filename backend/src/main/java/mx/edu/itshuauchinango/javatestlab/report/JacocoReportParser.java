package mx.edu.itshuauchinango.javatestlab.report;

import org.springframework.stereotype.Component;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Lee target/site/jacoco/jacoco.xml (generado dentro del contenedor y visible en el host
 * porque el proyecto se monta como volumen) y extrae la cobertura de RAMAS agregada de
 * todo el proyecto, que es lo que exige el requisito de "Caja blanca".
 */
@Component
public class JacocoReportParser {

    public record CoverageResult(int missed, int covered) {
        public int total() {
            return missed + covered;
        }

        public double percent() {
            return total() == 0 ? 100.0 : (covered * 100.0) / total();
        }
    }

    public Optional<CoverageResult> parseBranchCoverage(Path projectDir) {
        Path reportPath = projectDir.resolve("target/site/jacoco/jacoco.xml");
        if (!Files.exists(reportPath)) {
            return Optional.empty();
        }
        try {
            var factory = DocumentBuilderFactory.newInstance();
            // Se desactiva la carga del DTD externo (report.dtd de jacoco.org): no es
            // necesaria para leer los contadores y evita depender de red y riesgos XXE.
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setExpandEntityReferences(false);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", false);

            var builder = factory.newDocumentBuilder();
            var document = builder.parse(reportPath.toFile());
            Element raiz = document.getDocumentElement(); // <report>

            NodeList hijos = raiz.getChildNodes();
            for (int i = 0; i < hijos.getLength(); i++) {
                Node nodo = hijos.item(i);
                if (nodo.getNodeType() == Node.ELEMENT_NODE
                        && "counter".equals(nodo.getNodeName())
                        && "BRANCH".equals(((Element) nodo).getAttribute("type"))) {
                    Element counter = (Element) nodo;
                    int missed = Integer.parseInt(counter.getAttribute("missed"));
                    int covered = Integer.parseInt(counter.getAttribute("covered"));
                    return Optional.of(new CoverageResult(missed, covered));
                }
            }
            // Sin ramas en el código (ej. clase sin condicionales): se considera 100% cubierto.
            return Optional.of(new CoverageResult(0, 0));
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}
