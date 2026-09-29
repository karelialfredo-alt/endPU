package mx.edu.itshuauchinango.javatestlab.generation;

import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;

import java.util.List;

/**
 * Contrato para generar, en una sola llamada, las clases de prueba JUnit 5 de todos los
 * tipos solicitados. Única implementación: GeminiTestGeneratorClient (API de Google
 * Gemini). Se mantiene como interfaz, separada de la implementación concreta, para que
 * TestOrchestrationService no dependa de los detalles de la Generative Language API y por
 * si en el futuro se agrega otro proveedor.
 */
public interface TestGeneratorClient {

    GeneratedTestSuite generate(String userCode, String userClassName, List<TestType> requestedTypes);
}
