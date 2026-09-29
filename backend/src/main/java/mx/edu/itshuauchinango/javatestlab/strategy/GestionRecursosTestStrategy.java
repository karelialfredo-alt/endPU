package mx.edu.itshuauchinango.javatestlab.strategy;

import mx.edu.itshuauchinango.javatestlab.config.AppProperties;
import mx.edu.itshuauchinango.javatestlab.sandbox.DockerSandboxExecutor;
import mx.edu.itshuauchinango.javatestlab.sandbox.MavenProjectScaffolder;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.springframework.stereotype.Component;

/** Si maneja recursos (AutoCloseable), valida que se liberen correctamente incluso si hay una excepción. */
@Component
public class GestionRecursosTestStrategy extends AbstractMavenTestStrategy {

    public GestionRecursosTestStrategy(MavenProjectScaffolder scaffolder, DockerSandboxExecutor executor, AppProperties appProperties) {
        super(scaffolder, executor, appProperties);
    }

    @Override
    public TestType getType() {
        return TestType.GESTION_RECURSOS;
    }
}
