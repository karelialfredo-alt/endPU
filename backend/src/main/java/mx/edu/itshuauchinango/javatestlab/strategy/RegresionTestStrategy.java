package mx.edu.itshuauchinango.javatestlab.strategy;

import mx.edu.itshuauchinango.javatestlab.config.AppProperties;
import mx.edu.itshuauchinango.javatestlab.sandbox.DockerSandboxExecutor;
import mx.edu.itshuauchinango.javatestlab.sandbox.MavenProjectScaffolder;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.springframework.stereotype.Component;

/** Fija el comportamiento actual como línea base, para detectar cambios accidentales en refactors. */
@Component
public class RegresionTestStrategy extends AbstractMavenTestStrategy {

    public RegresionTestStrategy(MavenProjectScaffolder scaffolder, DockerSandboxExecutor executor, AppProperties appProperties) {
        super(scaffolder, executor, appProperties);
    }

    @Override
    public TestType getType() {
        return TestType.REGRESION;
    }
}
