package mx.edu.itshuauchinango.javatestlab.compilation;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extrae el nombre del tipo de nivel superior (class/interface/enum/record) de un
 * fragmento de código Java, para poder nombrar el archivo .java tal como exige el
 * compilador ("NombreDeClase.java" debe contener "class NombreDeClase").
 *
 * Es una extracción basada en expresiones regulares, no un parser completo: es
 * intencionalmente simple porque el compilador (javax.tools.JavaCompiler) es quien
 * valida de verdad la sintaxis; esta clase solo necesita "adivinar" el nombre para
 * poder escribir el archivo antes de invocar al compilador.
 */
public final class SourceClassNameExtractor {

    // Declaración pública explícita: "public class Foo", "public final class Foo", etc.
    private static final Pattern PUBLIC_TYPE = Pattern.compile(
            "public\\s+(?:final\\s+|abstract\\s+|sealed\\s+|non-sealed\\s+)*" +
                    "(class|interface|enum|record)\\s+(\\w+)");

    // Cualquier declaración de tipo de nivel superior, por si no hay modificador public
    // (Java permite compilar una clase package-private como archivo suelto).
    private static final Pattern ANY_TYPE = Pattern.compile(
            "(?:^|\\s)(?:final\\s+|abstract\\s+|sealed\\s+|non-sealed\\s+)*" +
                    "(class|interface|enum|record)\\s+(\\w+)");

    private SourceClassNameExtractor() {
    }

    /**
     * @throws IllegalArgumentException si no se encuentra ninguna declaración de tipo,
     *                                   con un mensaje pensado para mostrarse al usuario.
     */
    public static String extract(String javaSource) {
        Matcher publicMatcher = PUBLIC_TYPE.matcher(javaSource);
        if (publicMatcher.find()) {
            return publicMatcher.group(2);
        }
        Matcher anyMatcher = ANY_TYPE.matcher(javaSource);
        if (anyMatcher.find()) {
            return anyMatcher.group(2);
        }
        throw new IllegalArgumentException(
                "No se encontró ninguna declaración de clase, interfaz, enum o record en el código pegado.");
    }
}
