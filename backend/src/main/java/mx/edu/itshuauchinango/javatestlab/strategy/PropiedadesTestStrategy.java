package mx.edu.itshuauchinango.javatestlab.strategy;

import mx.edu.itshuauchinango.javatestlab.config.AppProperties;
import mx.edu.itshuauchinango.javatestlab.sandbox.DockerSandboxExecutor;
import mx.edu.itshuauchinango.javatestlab.sandbox.MavenProjectScaffolder;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.springframework.stereotype.Component;

/** Genera varios valores de entrada variados y verifica que una propiedad/invariante se cumpla siempre. */
@Component
public class PropiedadesTestStrategy extends AbstractMavenTestStrategy {

    public PropiedadesTestStrategy(MavenProjectScaffolder scaffolder, DockerSandboxExecutor executor, AppProperties appProperties) {
        super(scaffolder, executor, appProperties);
    }

    @Override
    public TestType getType() {
        return TestType.PROPIEDADES;
    }
}
