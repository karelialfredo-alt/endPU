package mx.edu.itshuauchinango.javatestlab.generation;

import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Convierte el texto que devuelve Gemini (uno o más bloques
 * {@code <<<TEST tipo="..." clase="...">>> ...código... <<<FIN>>>}) en un
 * {@link GeneratedTestSuite}, validando que estén todos los tipos pedidos.
 *
 * Se usa este formato de delimitadores en vez de pedirle al modelo que devuelva el código
 * fuente como valor de un campo JSON a propósito: un LLM escribiendo JSON "a mano" comete
 * errores de escape con código Java real (comillas, backslashes, saltos de línea), lo que en
 * la práctica producía JSON inválido. Con delimitadores, el código va tal cual, sin escapar
 * nada, eliminando esa clase de error de raíz.
 */
final class GeneratedTestSuiteParser {

    private static final Pattern BLOQUE = Pattern.compile(
            "<<<TEST\\s+tipo=\"(\\w+)\"\\s+clase=\"([^\"]+)\">>>\\R(.*?)<<<FIN>>>",
            Pattern.DOTALL);

    private GeneratedTestSuiteParser() {
    }

    static GeneratedTestSuite parse(String textoCompleto, List<TestType> requestedTypes) {
        Map<TestType, GeneratedTestSuite.GeneratedClass> encontrados = new EnumMap<>(TestType.class);

        Matcher matcher = BLOQUE.matcher(textoCompleto);
        while (matcher.find()) {
            TestType tipo;
            try {
                tipo = TestType.valueOf(matcher.group(1));
            } catch (IllegalArgumentException e) {
                continue; // el modelo devolvió un identificador de tipo que no reconocemos: se ignora
            }
            String className = matcher.group(2).trim();
            String source = limpiarBloqueDeCodigo(matcher.group(3));
            encontrados.put(tipo, new GeneratedTestSuite.GeneratedClass(className, source));
        }

        Map<TestType, GeneratedTestSuite.GeneratedClass> classes = new EnumMap<>(TestType.class);
        for (TestType tipo : requestedTypes) {
            GeneratedTestSuite.GeneratedClass clase = encontrados.get(tipo);
            if (clase == null) {
                throw new TestGenerationException(
                        "El modelo no devolvió una clase de prueba para el tipo \"" + tipo.label() + "\".");
            }
            if (clase.className().isBlank() || clase.source().isBlank()) {
                throw new TestGenerationException(
                        "La clase de prueba generada para \"" + tipo.label() + "\" viene incompleta.");
            }
            classes.put(tipo, clase);
        }

        return new GeneratedTestSuite(classes);
    }

    /** Por si el modelo, pese a las instrucciones, rodea el código con un bloque markdown
     *  (```java ... ```): se quita, sin tocar el resto del formato. */
    private static String limpiarBloqueDeCodigo(String bruto) {
        String codigo = bruto.strip();
        if (codigo.startsWith("```")) {
            int saltoLinea = codigo.indexOf('\n');
            codigo = saltoLinea >= 0 ? codigo.substring(saltoLinea + 1) : "";
        }
        if (codigo.endsWith("```")) {
            int ultimoSalto = codigo.lastIndexOf('\n');
            codigo = ultimoSalto >= 0 ? codigo.substring(0, ultimoSalto) : "";
        }
        return codigo.strip();
    }
}
