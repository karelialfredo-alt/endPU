package mx.edu.itshuauchinango.javatestlab.orchestration;

import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Component
public class AstChangeDetector {

    public record AstDiffResult(
            boolean parseable,
            List<String> modifiedMethods,
            List<String> addedMethods,
            List<String> removedMethods,
            String summary
    ) {
        public boolean hasChanges() {
            return !modifiedMethods.isEmpty() || !addedMethods.isEmpty() || !removedMethods.isEmpty();
        }

        public List<String> impactedMethods() {
            List<String> impacted = new ArrayList<>();
            impacted.addAll(modifiedMethods);
            impacted.addAll(addedMethods);
            return impacted;
        }
    }

    public AstDiffResult detectChanges(String previousCode, String currentCode) {
        if (currentCode == null || currentCode.isBlank()) {
            return new AstDiffResult(false, List.of(), List.of(), List.of(), "Código actual vacío");
        }

        ParserConfiguration config = new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21);
        StaticJavaParser.setConfiguration(config);

        Optional<CompilationUnit> currentCuOpt = parseQuietly(currentCode);
        if (currentCuOpt.isEmpty()) {
            return new AstDiffResult(false, List.of(), List.of(), List.of(),
                    "No se pudo construir el AST del código actual");
        }

        Map<String, String> currentMethods = extractNormalizedMethods(currentCuOpt.get());

        if (previousCode == null || previousCode.isBlank()) {
            List<String> added = new ArrayList<>(currentMethods.keySet());
            return new AstDiffResult(true, List.of(), added, List.of(),
                    "Sin versión previa; métodos detectados: " + added);
        }

        Optional<CompilationUnit> prevCuOpt = parseQuietly(previousCode);
        if (prevCuOpt.isEmpty()) {
            return new AstDiffResult(false, List.of(), List.of(), List.of(),
                    "No se pudo construir el AST de la versión anterior");
        }

        Map<String, String> previousMethods = extractNormalizedMethods(prevCuOpt.get());

        List<String> modified = new ArrayList<>();
        List<String> added = new ArrayList<>();
        List<String> removed = new ArrayList<>();

        for (Map.Entry<String, String> entry : currentMethods.entrySet()) {
            String signature = entry.getKey();
            String normalizedBody = entry.getValue();
            if (!previousMethods.containsKey(signature)) {
                added.add(signature);
            } else if (!Objects.equals(previousMethods.get(signature), normalizedBody)) {
                modified.add(signature);
            }
        }

        for (String prevSignature : previousMethods.keySet()) {
            if (!currentMethods.containsKey(prevSignature)) {
                removed.add(prevSignature);
            }
        }

        String summary = "Modificados: %s | Agregados: %s | Eliminados: %s"
                .formatted(modified, added, removed);

        return new AstDiffResult(true, modified, added, removed, summary);
    }

    private Optional<CompilationUnit> parseQuietly(String source) {
        try {
            return Optional.of(StaticJavaParser.parse(source));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private Map<String, String> extractNormalizedMethods(CompilationUnit cu) {
        Map<String, String> methods = new LinkedHashMap<>();
        List<MethodDeclaration> declarations = cu.findAll(MethodDeclaration.class);
        for (MethodDeclaration method : declarations) {
            String signature = method.getDeclarationAsString(false, false, true);
            String normalizedBody = method.getBody()
                    .map(body -> body.toString().replaceAll("\\s+", " ").trim())
                    .orElse("<abstract-or-native>");
            // Si hay métodos sobrecargados con la misma firma simple, evitamos colisión
            String key = methods.containsKey(signature)
                    ? signature + "#" + CallableDeclaration.class.getSimpleName() + "@" + methods.size()
                    : signature;
            methods.put(key, normalizedBody);
        }
        return methods;
    }
}
