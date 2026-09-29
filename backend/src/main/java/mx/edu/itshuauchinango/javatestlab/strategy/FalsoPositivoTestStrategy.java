package mx.edu.itshuauchinango.javatestlab.strategy;

import mx.edu.itshuauchinango.javatestlab.config.AppProperties;
import mx.edu.itshuauchinango.javatestlab.mutation.KnownDefectMutator;
import mx.edu.itshuauchinango.javatestlab.orchestration.TestOutcome;
import mx.edu.itshuauchinango.javatestlab.report.MavenOutputParser;
import mx.edu.itshuauchinango.javatestlab.sandbox.DockerSandboxExecutor;
import mx.edu.itshuauchinango.javatestlab.sandbox.MavenProjectScaffolder;
import mx.edu.itshuauchinango.javatestlab.sandbox.SandboxExecutionException;
import mx.edu.itshuauchinango.javatestlab.sandbox.SandboxExecutionResult;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.List;

/**
 * Falso positivo: verifica que las pruebas generadas NO pasen de forma trivial. Se
 * introduce un defecto conocido y determinista (KnownDefectMutator) en el código del
 * usuario y se reejecuta la MISMA clase de prueba; si sigue pasando, la prueba de "falso
 * positivo" falla (porque demuestra que las pruebas no detectan defectos reales).
 *
 * Requiere dos ejecuciones del sandbox (línea base + código mutado) sobre el mismo
 * proyecto Maven ya generado, reemplazando solo el archivo de código principal entre una
 * y otra.
 */
@Component
public class FalsoPositivoTestStrategy extends AbstractMavenTestStrategy {

    private final KnownDefectMutator mutator;

    public FalsoPositivoTestStrategy(MavenProjectScaffolder scaffolder, DockerSandboxExecutor executor,
                                      AppProperties appProperties, KnownDefectMutator mutator) {
        super(scaffolder, executor, appProperties);
        this.mutator = mutator;
    }

    @Override
    public TestType getType() {
        return TestType.FALSO_POSITIVO;
    }

    @Override
    public TestOutcome execute(ExecutionContext context) {
        Path projectDir = null;
        try {
            projectDir = scaffolder.scaffold(
                    context.userCode(), context.userClassName(),
                    context.generatedTest().source(), context.generatedTest().className());

            List<String> goals = mavenGoals(context);

            // 1) Línea base: las pruebas deben pasar contra el código ORIGINAL.
            SandboxExecutionResult baseline = executor.run(projectDir, goals, timeout());
            if (baseline.timedOut()) {
                return TestOutcome.error("Se agotó el tiempo límite en la ejecución base (código original).");
            }
            var resumenBaseline = MavenOutputParser.extractSummary(baseline.output());
            if (resumenBaseline.isEmpty()) {
                return TestOutcome.error("No se pudo compilar o ejecutar la prueba generada: " +
                        MavenOutputParser.extractCompileErrors(baseline.output()));
            }
            if (!resumenBaseline.get().allPassed()) {
                return TestOutcome.error(
                        "La prueba generada ni siquiera pasa contra el código original, no es posible " +
                                "evaluar si detecta defectos: " + MavenOutputParser.extractFailureDetails(baseline.output()));
            }

            // 2) Se introduce un defecto conocido y se reejecuta la MISMA prueba.
            KnownDefectMutator.ResultadoMutacion mutacion;
            try {
                mutacion = mutator.mutar(context.userCode());
            } catch (IllegalStateException e) {
                return TestOutcome.error(e.getMessage());
            }
            scaffolder.reemplazarCodigoPrincipal(projectDir, context.userClassName(), mutacion.codigoMutado());

            SandboxExecutionResult conDefecto = executor.run(projectDir, goals, timeout());
            if (conDefecto.timedOut()) {
                return TestOutcome.error("Se agotó el tiempo límite al ejecutar con el defecto introducido.");
            }
            var resumenConDefecto = MavenOutputParser.extractSummary(conDefecto.output());
            if (resumenConDefecto.isEmpty()) {
                // El defecto rompió la compilación: es una forma válida de "ser detectado".
                return TestOutcome.ok();
            }
            if (resumenConDefecto.get().allPassed()) {
                return TestOutcome.failed(
                        "Las pruebas siguieron pasando con un defecto conocido introducido: " + mutacion.descripcion());
            }
            return TestOutcome.ok(); // el defecto fue detectado: al menos un caso falló.
        } catch (SandboxExecutionException e) {
            return TestOutcome.error(e.getMessage());
        } catch (Exception e) {
            return TestOutcome.error("Error inesperado en la prueba de falso positivo: " + e.getMessage());
        } finally {
            scaffolder.limpiar(projectDir);
        }
    }
}
