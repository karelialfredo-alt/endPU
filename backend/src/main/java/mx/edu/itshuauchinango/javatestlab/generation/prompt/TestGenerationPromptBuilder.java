package mx.edu.itshuauchinango.javatestlab.generation.prompt;

import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Construye el prompt (sistema + usuario) que se envía al modelo en una única llamada para
 * generar las clases JUnit 5 de todos los tipos de prueba seleccionados. Mantener el texto
 * de cada definición aquí, en un solo lugar, evita que el criterio de "qué es una prueba de
 * límite / caja gris / etc." se desincronice entre el prompt y el resto del código.
 */
@Component
public class TestGenerationPromptBuilder {

    private static final Map<TestType, String> DEFINICIONES = Map.ofEntries(
            // --- Los 9 originales ---
            Map.entry(TestType.LIMITE, "Valores frontera: mínimo, máximo, mínimo-1, máximo+1, vacío, null, cero y negativos."),
            Map.entry(TestType.CAJA_NEGRA, "Particiones de equivalencia basadas SOLO en entradas/salidas esperadas, sin asumir nada de la implementación interna."),
            Map.entry(TestType.CAJA_GRIS, "Casos diseñados con conocimiento PARCIAL de la estructura (firmas de métodos, tipos, dependencias visibles) sin recorrer toda la lógica interna."),
            Map.entry(TestType.CAJA_BLANCA, "Casos pensados para maximizar la cobertura de sentencias y ramas de TODO el código (todas las ramas if/else, bucles, casos de switch)."),
            Map.entry(TestType.FALSO_POSITIVO, "Casos que verifiquen comportamiento real y específico del código (no asserts triviales como assertTrue(true)), de forma que un defecto en la lógica los haga fallar."),
            Map.entry(TestType.EXCEPCION, "Entradas inválidas que deben lanzar la excepción esperada, usando assertThrows; también validar que entradas válidas NO lancen excepciones inesperadas."),
            Map.entry(TestType.MUTATION, "Un conjunto de casos exhaustivo y con asserts específicos (no solo 'no lanza excepción'), pensado para que un motor de mutation testing (PIT) detecte la mayoría de los mutantes."),
            Map.entry(TestType.ESTADO, "Si la clase tiene estado interno observable, validar el estado inicial. Escribir un método @Test separado por CADA método público que modifica el estado y comprobar tras la llamada TODOS los getters, incluidos contadores e historiales. Si la especificación dice que una operación exitosa registra algo, verificarlo en cada operación, no solo en una. Validar que las operaciones rechazadas no cambien el estado. Si la clase no tiene estado, validar que operaciones repetidas sean consistentes (idempotencia/inmutabilidad)."),
            Map.entry(TestType.POSITIVA, "Entradas válidas y representativas del uso normal deben producir exactamente los resultados correctos."),

            // --- 20 tipos adicionales ---
            Map.entry(TestType.NEGATIVA, "Entradas inválidas que, según el contrato del método, NO deben lanzar excepción: deben devolver un resultado de error controlado (código, valor vacío, booleano falso, etc.), sin romper la ejecución."),
            Map.entry(TestType.CONCURRENCIA, "Varios hilos (ej. con ExecutorService y CountDownLatch) invocando el mismo método/objeto al mismo tiempo; validar que no haya condiciones de carrera ni resultados inconsistentes."),
            Map.entry(TestType.RENDIMIENTO, "Validar, con assertTimeout de JUnit 5, que operaciones razonables se completen dentro de un tiempo límite razonable."),
            Map.entry(TestType.IDEMPOTENCIA, "Invocar la misma operación varias veces con la misma entrada debe producir siempre el mismo resultado (y, si aplica, el mismo estado final), sin efectos secundarios acumulativos inesperados."),
            Map.entry(TestType.NULABILIDAD, "Para cada parámetro de tipo referencia, probar explícitamente pasar null (uno a la vez) y verificar el comportamiento esperado (excepción específica o manejo explícito documentado)."),
            Map.entry(TestType.IGUALDAD, "Si la clase sobrescribe equals()/hashCode(), validar el contrato completo: reflexividad, simetría, transitividad y consistencia con hashCode. Si no lo sobrescribe, validar que use la igualdad por referencia por defecto."),
            Map.entry(TestType.INMUTABILIDAD, "Si la clase pretende ser inmutable, verificar que ningún método público permita modificar su estado interno tras la construcción (incluyendo copias defensivas de colecciones/arreglos expuestos)."),
            Map.entry(TestType.REGRESION, "Casos que fijan el comportamiento ACTUAL observado del código como línea base (valores concretos de salida para entradas representativas), útiles como red de seguridad ante refactors futuros."),
            Map.entry(TestType.GENERICOS, "Si la clase o método usa tipos genéricos, probar con al menos dos tipos concretos distintos y validar que no haya errores de tipo en tiempo de ejecución ni pérdida de type-safety."),
            Map.entry(TestType.INTERNACIONALIZACION, "Si el código maneja texto, fechas o números sensibles a la configuración regional, probar con al menos dos locales distintos (ej. Locale.US y un locale en español) y validar el formato esperado en cada uno."),
            Map.entry(TestType.SEGURIDAD, "Probar con entradas típicas de ataques de inyección (comillas, secuencias de escape, rutas con '../', fragmentos de script) para validar que el código las trate como datos, no las ejecute ni cause comportamiento inesperado."),
            Map.entry(TestType.CONTRATO_INTERFAZ, "Si la clase implementa una interfaz, validar que cumple el comportamiento esperado de esa interfaz (principio de sustitución de Liskov) con casos representativos de uso polimórfico."),
            Map.entry(TestType.PROPIEDADES, "En vez de casos puntuales, usar varios valores de entrada variados (una tabla amplia de casos) y verificar que una propiedad/invariante general del código se mantenga cierta para todos ellos."),
            Map.entry(TestType.PRECISION_NUMERICA, "Para cálculos con punto flotante, comparar resultados con una tolerancia explícita (delta) en vez de igualdad exacta, y probar casos límite de precisión (números muy grandes, muy pequeños o con muchos decimales)."),
            Map.entry(TestType.COMPARABILIDAD, "Si la clase implementa Comparable o se usa con Comparator, validar consistencia de compareTo (antisimetría, transitividad) y que ordenar una colección con ella produzca el orden esperado."),
            Map.entry(TestType.GESTION_RECURSOS, "Si la clase implementa AutoCloseable o maneja recursos externos, validar que close()/try-with-resources libere los recursos correctamente, incluso cuando ocurre una excepción a mitad de la operación."),
            Map.entry(TestType.VALORES_DEFECTO, "Validar los valores iniciales o por defecto de campos, parámetros opcionales o builders cuando no se proporciona un valor explícito."),
            Map.entry(TestType.ENCADENAMIENTO, "Si la clase usa un estilo fluido/builder (métodos que retornan this u otro builder), validar que encadenar varias llamadas produzca el resultado final correcto."),
            Map.entry(TestType.DOCUMENTACION, "Si hay comentarios Javadoc que describen el comportamiento esperado (@param, @return, @throws), generar casos que verifiquen que el código realmente cumple lo que la documentación promete."),
            Map.entry(TestType.CASOS_COMBINADOS, "Combinar dos o más parámetros de entrada variando ambos a la vez (no uno por uno) para detectar errores que solo aparecen en la interacción entre varios valores simultáneamente.")
    );

    public String buildSystemPrompt() {
        return """
                Eres un generador de pruebas unitarias JUnit 5 para Java 21. Debes producir una
                clase de prueba por cada tipo solicitado. Tu objetivo es DETECTAR DEFECTOS, no
                lograr que las pruebas pasen. La clase bajo prueba puede contener errores.

                Cómo decidir el resultado esperado (excepto en REGRESION):
                - Los comentarios y Javadoc de la clase son la especificación. Calcula cada valor
                  esperado a partir de ellos, NUNCA a partir de lo que hace la implementación.
                - Si el código contradice la especificación, la prueba DEBE fallar.
                - Si no hay comentarios, deduce el contrato de los nombres y firmas.
                - Si la especificación no dice que una entrada inválida lanza excepción, NO exijas
                  una: espera que la operación la rechace (ej. false) y que el estado no cambie.

                Exigencias por tipo (aplican solo si el tipo fue solicitado):
                - LIMITE: prueba el valor EXACTO de cada frontera, además del anterior y el siguiente.
                  Ejemplo: si se puede usar todo un recurso, usa exactamente el total.
                - EXCEPCION: prueba cada excepción que la especificación exige, también en constructores.
                - NULABILIDAD: pasa null en cada parámetro de referencia, uno a la vez, y verifica
                  el valor devuelto y que el estado no haya cambiado.
                - CONCURRENCIA: usa al menos 200 hilos que arranquen a la vez con CountDownLatch,
                  con una demanda mayor que el recurso disponible. Verifica el número EXACTO de
                  operaciones exitosas y el estado final.
                - ESTADO: ejecuta CADA método que modifica el estado y, después de cada llamada,
                  verifica TODOS los getters contra lo que exige la especificación.

                Reglas obligatorias para cada clase de prueba:
                - Debe empezar con "package sandbox;".
                - Debe ser una única clase pública de prueba, compilable de forma independiente con JUnit 5
                  (org.junit.jupiter.api.*), que importe y use la clase bajo prueba tal como fue provista
                  (está en el mismo paquete "sandbox", no hace falta importarla).
                - No debe declarar ni redefinir la clase bajo prueba, solo probarla.
                - No debe usar librerías externas a JUnit 5 y la biblioteca estándar de Java.
                - Los asserts deben ser específicos y verificables (valores concretos esperados vs. obtenidos),
                  nunca asserts triviales que siempre pasen.
                - Incluye solo los tipos de prueba solicitados, uno por cada tipo indicado.

                Tu única salida deben ser, uno tras otro, bloques con esta forma EXACTA (nada de
                texto antes, después o entre bloques; nada de bloques de código markdown; el
                código fuente va tal cual, SIN escapar comillas, saltos de línea ni backslashes):

                <<<TEST tipo="NOMBRE_DEL_TIPO" clase="NombreDeLaClaseDePrueba">>>
                package sandbox;

                ...código fuente completo de la clase de prueba...
                <<<FIN>>>

                Un bloque de estos por cada tipo de prueba solicitado. "tipo" debe ser
                exactamente uno de los identificadores indicados abajo (ej. "LIMITE",
                "CAJA_NEGRA"), y "clase" el nombre de la clase pública declarada en el código
                de ese bloque.
                """;
    }

    public String buildUserPrompt(String userCode, String userClassName, List<TestType> requestedTypes) {
        StringBuilder sb = new StringBuilder();
        sb.append("Clase bajo prueba (paquete sandbox, nombre público: ")
                .append(userClassName).append("):\n\n```java\n")
                .append(normalizarAPaqueteSandbox(userCode))
                .append("\n```\n\n");

        sb.append("Genera una clase de prueba JUnit 5 para cada uno de estos tipos, ")
                .append("usando exactamente estos identificadores como clave de cada tipo:\n\n");

        for (TestType type : requestedTypes) {
            sb.append("- \"").append(type.name()).append("\" (").append(type.label()).append("): ")
                    .append(DEFINICIONES.get(type)).append('\n');
        }

        return sb.toString();
    }

    public String buildUserPrompt(String userCode,
                                  String userClassName,
                                  List<TestType> requestedTypes,
                                  String adaptiveContext) {
        String basePrompt = buildUserPrompt(userCode, userClassName, requestedTypes);
        if (adaptiveContext == null || adaptiveContext.isBlank()) {
            return basePrompt;
        }
        return basePrompt
                + "\nContexto adaptativo (AST / MAPE-K):\n"
                + adaptiveContext.strip()
                + "\n";
    }

    /**
     * El prompt siempre le muestra al modelo el código ya reescrito con "package sandbox;",
     * que es el mismo paquete que usará MavenProjectScaffolder al escribir los archivos.
     * Así el modelo no necesita "adivinar" el paquete y sus imports quedan bien.
     */
    private String normalizarAPaqueteSandbox(String userCode) {
        return mx.edu.itshuauchinango.javatestlab.sandbox.PackageNormalizer.toSandboxPackage(userCode);
    }
}
