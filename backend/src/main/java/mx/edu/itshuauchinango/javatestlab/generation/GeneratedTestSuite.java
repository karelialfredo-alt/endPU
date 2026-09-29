package mx.edu.itshuauchinango.javatestlab.generation;

import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;

import java.util.Map;

/**
 * Resultado de pedirle a Gemini, en una sola llamada, las clases de prueba JUnit 5 para
 * todos los tipos de prueba seleccionados por el usuario.
 */
public record GeneratedTestSuite(Map<TestType, GeneratedClass> classes) {

    /** @param className nombre del tipo público declarado en {@code source} (sin ".java").
     *  @param source    código fuente completo de la clase de prueba (package sandbox; ...). */
    public record GeneratedClass(String className, String source) {
    }

    public GeneratedClass forType(TestType type) {
        return classes.get(type);
    }
}
