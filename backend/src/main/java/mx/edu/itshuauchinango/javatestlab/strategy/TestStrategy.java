package mx.edu.itshuauchinango.javatestlab.strategy;

import mx.edu.itshuauchinango.javatestlab.orchestration.TestOutcome;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;

/**
 * Contrato que debe cumplir cada tipo de prueba (patrón Strategy). El orquestador
 * (TestOrchestrationService) solo conoce esta interfaz: agregar un nuevo tipo de prueba
 * en el futuro implica crear una nueva clase que la implemente y registrarla como bean de
 * Spring, sin tocar ninguna de las estrategias existentes ni el orquestador.
 */
public interface TestStrategy {

    /** Tipo de prueba que implementa esta estrategia. */
    TestType getType();

    /** Ejecuta la prueba realmente (compila y corre código en el sandbox) y devuelve
     *  el resultado observado, nunca una opinión generada por un modelo de lenguaje. */
    TestOutcome execute(ExecutionContext context);
}
