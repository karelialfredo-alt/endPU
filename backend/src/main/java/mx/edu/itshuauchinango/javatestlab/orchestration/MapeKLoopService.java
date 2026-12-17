package mx.edu.itshuauchinango.javatestlab.orchestration;

import mx.edu.itshuauchinango.javatestlab.web.dto.TestResultResponse;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

@Service
public class MapeKLoopService {

    public record KnowledgeEntry(
            Instant timestamp,
            String className,
            List<String> impactedMethods,
            List<String> failedTypes,
            String astSummary
    ) {}

    public record PlanDecision(
            boolean differentialRegressionEnabled,
            List<String> focusedMethods,
            String knowledgeContextPrompt
    ) {}

    private final AstChangeDetector astChangeDetector;
    private final Map<String, List<KnowledgeEntry>> knowledgeBase = new ConcurrentHashMap<>();

    public MapeKLoopService(AstChangeDetector astChangeDetector) {
        this.astChangeDetector = astChangeDetector;
    }

    /** M - Monitor: evalúa si hay versión anterior comparable. */
    public boolean monitorHasPreviousVersion(String previousCode, String currentCode) {
        return previousCode != null
                && !previousCode.isBlank()
                && !previousCode.strip().equals(currentCode.strip());
    }

    /** A - Analyze: detecta métodos modificados/agregados/eliminados mediante AST. */
    public AstChangeDetector.AstDiffResult analyze(String previousCode, String currentCode) {
        return astChangeDetector.detectChanges(previousCode, currentCode);
    }

    /** P - Plan: define si corre oráculo diferencial, qué métodos enfocar y qué contexto de K inyectar. */
    public PlanDecision plan(String className,
                             boolean hasPreviousVersion,
                             AstChangeDetector.AstDiffResult diffResult,
                             List<TestType> requestedTypes) {
        boolean wantsRegression = requestedTypes.contains(TestType.REGRESION);
        boolean runDifferential = hasPreviousVersion && wantsRegression;

        List<String> focused = diffResult.parseable()
                ? diffResult.impactedMethods()
                : List.of();

        List<KnowledgeEntry> history = knowledgeBase.getOrDefault(className, List.of());
        String knowledgePrompt = buildKnowledgePrompt(history, focused);

        return new PlanDecision(runDifferential, focused, knowledgePrompt);
    }

    /** E - Execute: ejecuta el plan usando la función de ejecución/comparación provista. */
    public List<TestResultResponse> execute(PlanDecision plan,
                                            Function<PlanDecision, List<TestResultResponse>> executor) {
        return executor.apply(plan);
    }

    /** K - Knowledge: registra el resultado de la iteración para futuras ejecuciones. */
    public void updateKnowledge(String className,
                                AstChangeDetector.AstDiffResult diffResult,
                                List<TestResultResponse> results) {
        List<String> failedTypes = results.stream()
        .filter(r -> !"OK".equalsIgnoreCase(r.status()))
        .map(r -> r.type())
        .toList();


        KnowledgeEntry entry = new KnowledgeEntry(
                Instant.now(),
                className,
                diffResult.impactedMethods(),
                failedTypes,
                diffResult.summary()
        );

        knowledgeBase.compute(className, (k, existing) -> {
            List<KnowledgeEntry> updated = existing == null
                    ? new ArrayList<>()
                    : new ArrayList<>(existing);
            updated.add(entry);
            // Conservamos las últimas 20 iteraciones por clase
            if (updated.size() > 20) {
                updated.remove(0);
            }
            return updated;
        });
    }

    public List<KnowledgeEntry> getKnowledgeHistory(String className) {
        return Collections.unmodifiableList(
                knowledgeBase.getOrDefault(className, List.of()));
    }

    private String buildKnowledgePrompt(List<KnowledgeEntry> history, List<String> focusedMethods) {
        StringBuilder sb = new StringBuilder();
        if (!focusedMethods.isEmpty()) {
            sb.append("Métodos modificados o nuevos detectados por AST (prioriza pruebas dirigidas a estos): ")
                    .append(String.join(", ", focusedMethods))
                    .append(".\n");
        }
        if (!history.isEmpty()) {
            KnowledgeEntry last = history.get(history.size() - 1);
            sb.append("Historial previo (Knowledge): en la última ejecución sobre ")
                    .append(last.className())
                    .append(" se observaron cambios [").append(last.astSummary()).append("]")
                    .append(" y tipos con fallo/observación: ").append(last.failedTypes()).append(".\n");
        }
        return sb.toString();
    }
}
