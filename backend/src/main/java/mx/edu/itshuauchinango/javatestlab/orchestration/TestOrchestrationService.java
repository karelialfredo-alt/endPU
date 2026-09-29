package mx.edu.itshuauchinango.javatestlab.orchestration;

import mx.edu.itshuauchinango.javatestlab.compilation.CompilationResult;
import mx.edu.itshuauchinango.javatestlab.compilation.JavaCompilationService;
import mx.edu.itshuauchinango.javatestlab.generation.GeneratedTestSuite;
import mx.edu.itshuauchinango.javatestlab.generation.TestGenerationException;
import mx.edu.itshuauchinango.javatestlab.generation.TestGeneratorClient;
import mx.edu.itshuauchinango.javatestlab.strategy.ExecutionContext;
import mx.edu.itshuauchinango.javatestlab.strategy.TestStrategy;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestResultResponse;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Coordina el flujo completo de POST /api/tests/run:
 *
 * 1) Valida que el código del usuario compile (JavaCompilationService).
 * 2) Genera, en una sola llamada a Gemini, las clases de prueba de todos los tipos
 *    seleccionados (GeminiTestGeneratorClient).
 * 3) Delega la ejecución de cada tipo a su Strategy correspondiente (patrón Strategy) y
 *    traduce el resultado a la fila del informe que espera el frontend.
 *
 * El orquestador solo conoce la interfaz TestStrategy: agregar un tipo de prueba nuevo no
 * requiere modificar esta clase, solo registrar una nueva implementación como @Component.
 */
@Service
public class TestOrchestrationService {

    private static final Logger log = LoggerFactory.getLogger(TestOrchestrationService.class);

    private final JavaCompilationService compilationService;
    private final TestGeneratorClient generatorClient;
    private final Map<TestType, TestStrategy> strategiesPorTipo;

    public TestOrchestrationService(JavaCompilationService compilationService,
                                     TestGeneratorClient generatorClient,
                                     List<TestStrategy> strategies) {
        this.compilationService = compilationService;
        this.generatorClient = generatorClient;
        this.strategiesPorTipo = new EnumMap<>(TestType.class);
        for (TestStrategy strategy : strategies) {
            this.strategiesPorTipo.put(strategy.getType(), strategy);
        }
    }

    public List<TestResultResponse> run(String userCode, List<String> testTypeNames) {
        List<TestType> tiposSolicitados = parseTipos(testTypeNames);

        CompilationResult compilationResult = compilationService.compile(userCode);
        if (!compilationResult.success()) {
            return filaDeErrorParaTodos(tiposSolicitados,
                    "El código no compila:\n" + compilationResult.diagnosticsText());
        }

        GeneratedTestSuite suite;
        try {
            suite = generatorClient.generate(userCode, compilationResult.className(), tiposSolicitados);
        } catch (TestGenerationException e) {
            log.warn("Falló la generación de pruebas con Gemini: {}", e.getMessage());
            return filaDeErrorParaTodos(tiposSolicitados, e.getMessage());
        }

        List<TestResultResponse> informe = new ArrayList<>();
        for (TestType tipo : tiposSolicitados) {
            informe.add(ejecutarUno(tipo, userCode, compilationResult.className(), suite));
        }
        return informe;
    }

    private TestResultResponse ejecutarUno(TestType tipo, String userCode, String className, GeneratedTestSuite suite) {
        TestStrategy strategy = strategiesPorTipo.get(tipo);
        if (strategy == null) {
            return TestResultResponse.error(tipo.name(),
                    "No hay una estrategia implementada todavía para el tipo \"" + tipo.label() + "\".");
        }

        var claseGenerada = suite.forType(tipo);
        if (claseGenerada == null) {
            return TestResultResponse.error(tipo.name(), "El modelo no generó una clase de prueba para este tipo.");
        }

        TestOutcome outcome = strategy.execute(new ExecutionContext(userCode, className, claseGenerada));
        return switch (outcome.status()) {
            case OK -> TestResultResponse.ok(tipo.name());
            case FAILED -> TestResultResponse.failed(tipo.name(), outcome.explanation());
            case ERROR -> TestResultResponse.error(tipo.name(), outcome.explanation());
        };
    }

    private List<TestType> parseTipos(List<String> nombres) {
        List<TestType> tipos = new ArrayList<>();
        for (String nombre : nombres) {
            try {
                tipos.add(TestType.valueOf(nombre.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Tipo de prueba desconocido: \"" + nombre + "\".");
            }
        }
        return tipos;
    }

    private List<TestResultResponse> filaDeErrorParaTodos(List<TestType> tipos, String explicacion) {
        return tipos.stream()
                .map(t -> TestResultResponse.error(t.name(), explicacion))
                .toList();
    }
}
