package mx.edu.itshuauchinango.javatestlab.sandbox;

import java.util.regex.Pattern;

/**
 * Reescribe (o agrega) la declaración de paquete de un fragmento de código Java para que
 * siempre quede en el paquete fijo "sandbox". Todo el código que se ejecuta de forma
 * aislada (el del usuario y el generado por Gemini) vive en este único paquete, lo que
 * simplifica la plantilla de Maven (pom-template.xml) y la configuración de PIT, que
 * apuntan directamente a "sandbox.*" sin necesidad de variables.
 */
public final class PackageNormalizer {

    private static final Pattern PACKAGE_DECLARATION =
            Pattern.compile("^\\s*package\\s+[\\w.]+\\s*;", Pattern.MULTILINE);

    private PackageNormalizer() {
    }

    public static String toSandboxPackage(String javaSource) {
        var matcher = PACKAGE_DECLARATION.matcher(javaSource);
        if (matcher.find()) {
            return matcher.replaceFirst("package sandbox;");
        }
        return "package sandbox;\n\n" + javaSource;
    }
}
