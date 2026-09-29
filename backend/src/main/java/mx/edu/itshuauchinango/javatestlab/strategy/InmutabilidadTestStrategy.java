package mx.edu.itshuauchinango.javatestlab.strategy;

import mx.edu.itshuauchinango.javatestlab.config.AppProperties;
import mx.edu.itshuauchinango.javatestlab.sandbox.DockerSandboxExecutor;
import mx.edu.itshuauchinango.javatestlab.sandbox.MavenProjectScaffolder;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.springframework.stereotype.Component;

/** Verifica que el objeto no pueda modificarse después de construido (si pretende ser inmutable). */
@Component
public class InmutabilidadTestStrategy extends AbstractMavenTestStrategy {

    public InmutabilidadTestStrategy(MavenProjectScaffolder scaffolder, DockerSandboxExecutor executor, AppProperties appProperties) {
        super(scaffolder, executor, appProperties);
    }

    @Override
    public TestType getType() {
        return TestType.INMUTABILIDAD;
    }
}
