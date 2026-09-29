package mx.edu.itshuauchinango.javatestlab.report;

import org.springframework.stereotype.Component;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Lee target/pit-reports/mutations.xml (PIT, con timestampedReports=false en la plantilla
 * de pom, por lo que siempre queda en esa ruta fija) y calcula el "mutation score" exigido
 * por el tipo de prueba "Mutation test", además de listar los mutantes sobrevivientes para
 * la explicación del informe.
 */
@Component
public class PitestReportParser {

    private static final int MAX_MUTANTES_EN_EXPLICACION = 5;

    public record MutationResult(int total, int killed, List<String> mutantesSobrevivientes) {
        public double scorePercent() {
            return total == 0 ? 100.0 : (killed * 100.0) / total;
        }
    }

    public Optional<MutationResult> parse(Path projectDir) {
        Path reportPath = projectDir.resolve("target/pit-reports/mutations.xml");
        if (!Files.exists(reportPath)) {
            return Optional.empty();
        }
        try {
            var factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setExpandEntityReferences(false);

            var builder = factory.newDocumentBuilder();
            var document = builder.parse(reportPath.toFile());
            NodeList mutaciones = document.getElementsByTagName("mutation");

            int total = mutaciones.getLength();
            int killed = 0;
            List<String> sobrevivientes = new ArrayList<>();

            for (int i = 0; i < total; i++) {
                Element mutacion = (Element) mutaciones.item(i);
                boolean detectada = Boolean.parseBoolean(mutacion.getAttribute("detected"));
                // "status" es un ATRIBUTO de <mutation> (ej. status='SURVIVED'), no un
                // elemento hijo — a diferencia de mutatedClass/mutatedMethod/etc., que sí lo son.
                String estado = mutacion.getAttribute("status");
                if (detectada) {
                    killed++;
                } else if (sobrevivientes.size() < MAX_MUTANTES_EN_EXPLICACION) {
                    String clase = textoDe(mutacion, "mutatedClass");
                    String metodo = textoDe(mutacion, "mutatedMethod");
                    String linea = textoDe(mutacion, "lineNumber");
                    String descripcion = textoDe(mutacion, "description");
                    sobrevivientes.add("%s.%s:%s [%s] %s".formatted(clase, metodo, linea, estado, descripcion));
                }
            }

            return Optional.of(new MutationResult(total, killed, sobrevivientes));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private String textoDe(Element padre, String tagName) {
        NodeList lista = padre.getElementsByTagName(tagName);
        if (lista.getLength() == 0) {
            return "";
        }
        Node nodo = lista.item(0).getFirstChild();
        return nodo == null ? "" : nodo.getNodeValue();
    }
}
