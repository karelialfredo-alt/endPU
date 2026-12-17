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
import org.springframework.beans.factory.annotation.Autowired;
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
 * 2) Ejecuta el lazo adaptativo MAPE-K (Monitor, Analyze, Plan, Execute, Knowledge)
 *    apoyado en análisis AST (JavaParser) cuando aplica.
 * 3) Genera, en una sola llamada a Gemini, las clases de prueba de todos los tipos
 *    seleccionados (TestGeneratorClient), inyectando el contexto adaptativo del plan.
 * 4) Delega la ejecución de cada tipo a su Strategy correspondiente (patrón Strategy) y
 *    traduce el resultado a la fila del informe que espera el frontend.
 */
@Service
public class TestOrchestrationService {

    private static final Logger log = LoggerFactory.getLogger(TestOrchestrationService.class);

    private final JavaCompilationService compilationService;
    private final TestGeneratorClient generatorClient;
    private final Map<TestType, TestStrategy> strategiesPorTipo;
    private final MapeKLoopService mapeKLoopService;

    public TestOrchestrationService(JavaCompilationService compilationService,
                                  TestGeneratorClient generatorClient,
                                  List<TestStrategy> strategies) {
        this(compilationService, generatorClient, strategies, new MapeKLoopService(new AstChangeDetector()));
    }

    @Autowired
    public TestOrchestrationService(JavaCompilationService compilationService,
                                  TestGeneratorClient generatorClient,
                                  List<TestStrategy> strategies,
                                  MapeKLoopService mapeKLoopService) {
        this.compilationService = compilationService;
        this.generatorClient = generatorClient;
        this.strategiesPorTipo = new EnumMap<>(TestType.class);
        for (TestStrategy strategy : strategies) {
            this.strategiesPorTipo.put(strategy.getType(), strategy);
        }
        this.mapeKLoopService = mapeKLoopService != null
                ? mapeKLoopService
                : new MapeKLoopService(new AstChangeDetector());
    }

    public List<TestResultResponse> run(String userCode, List<String> testTypeNames) {
        return run(userCode, testTypeNames, null);
    }

    public List<TestResultResponse> run(String userCode, List<String> testTypeNames, String previousCode) {
        List<TestType> tiposSolicitados = parseTipos(testTypeNames);

        CompilationResult compilationResult = compilationService.compile(userCode);
        if (!compilationResult.success()) {
            return filaDeErrorParaTodos(tiposSolicitados,
                    "El código no compila:\n" + compilationResult.diagnosticsText());
        }

        String className = compilationResult.className();

        // M (Monitor) + A (Analyze) + P (Plan)
        boolean tieneVersionAnterior = mapeKLoopService.monitorHasPreviousVersion(previousCode, userCode)
                && esLaMismaClase(previousCode, className);
        AstChangeDetector.AstDiffResult diffResult = mapeKLoopService.analyze(previousCode, userCode);
        MapeKLoopService.PlanDecision plan = mapeKLoopService.plan(
                className, tieneVersionAnterior, diffResult, tiposSolicitados);

        if (diffResult.parseable() && diffResult.hasChanges()) {
            log.debug("Análisis AST para {}: {}", className, diffResult.summary());
        }

        GeneratedTestSuite suite;
        try {
            suite = generatorClient.generate(
                    userCode,
                    className,
                    tiposSolicitados,
                    plan.knowledgeContextPrompt());
        } catch (TestGenerationException e) {
            log.warn("Falló la generación de pruebas con Gemini: {}", e.getMessage());
            return filaDeErrorParaTodos(tiposSolicitados, e.getMessage());
        }

        // E (Execute)
        List<TestResultResponse> informe = mapeKLoopService.execute(plan, activePlan -> {
            List<TestResultResponse> filas = new ArrayList<>();
            for (TestType tipo : tiposSolicitados) {
                filas.add(tipo == TestType.REGRESION && activePlan.differentialRegressionEnabled()
                        ? compararVersiones(previousCode, userCode, className)
                        : ejecutarUno(tipo, userCode, className, suite));
            }
            return filas;
        });

        // K (Knowledge)
        mapeKLoopService.updateKnowledge(className, diffResult, informe);
        return informe;
    }

    private boolean esLaMismaClase(String anterior, String className) {
        CompilationResult previa = compilationService.compile(anterior);
        return previa.success() && className.equals(previa.className());
    }

    /**
     * Oráculo diferencial: las pruebas se generan a partir de la versión ANTERIOR, deben
     * pasar contra ella y después se ejecutan contra la versión nueva. Una falla en la
     * nueva señala un cambio de comportamiento (no distingue si fue intencional).
     */
    private TestResultResponse compararVersiones(String anterior, String nueva, String className) {
        String tipo = TestType.REGRESION.name();

        GeneratedTestSuite suite;
        try {
            suite = generatorClient.generate(anterior, className, List.of(TestType.REGRESION));
        } catch (TestGenerationException e) {
            return TestResultResponse.error(tipo, e.getMessage());
        }

        TestResultResponse enAnterior = ejecutarUno(TestType.REGRESION, anterior, className, suite);
        if (!"OK".equals(enAnterior.status())) {
            return TestResultResponse.error(tipo,
                    "Las pruebas generadas no pasan con la versión anterior; vuelve a ejecutar. "
                            + enAnterior.explanation());
        }

        TestResultResponse enNueva = ejecutarUno(TestType.REGRESION, nueva, className, suite);
        if ("FAILED".equals(enNueva.status())) {
            return TestResultResponse.failed(tipo,
                    "Cambio de comportamiento respecto a la versión anterior: " + enNueva.explanation());
        }
        return enNueva;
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
