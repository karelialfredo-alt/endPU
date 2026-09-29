package mx.edu.itshuauchinango.javatestlab.strategy;

import mx.edu.itshuauchinango.javatestlab.generation.GeneratedTestSuite;

/**
 * Datos que el orquestador le pasa a cada Strategy para ejecutar su tipo de prueba:
 * el código original del usuario y la clase de prueba JUnit 5 que Gemini generó
 * específicamente para ese tipo.
 */
public record ExecutionContext(
        String userCode,
        String userClassName,
        GeneratedTestSuite.GeneratedClass generatedTest
) {
}
