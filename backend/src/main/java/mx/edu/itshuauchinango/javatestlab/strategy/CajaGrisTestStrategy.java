package mx.edu.itshuauchinango.javatestlab.strategy;

import mx.edu.itshuauchinango.javatestlab.config.AppProperties;
import mx.edu.itshuauchinango.javatestlab.sandbox.DockerSandboxExecutor;
import mx.edu.itshuauchinango.javatestlab.sandbox.MavenProjectScaffolder;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.springframework.stereotype.Component;

/** Casos con conocimiento parcial de la estructura (firmas, tipos, dependencias), sin recorrer toda la lógica interna. */
@Component
public class CajaGrisTestStrategy extends AbstractMavenTestStrategy {

    public CajaGrisTestStrategy(MavenProjectScaffolder scaffolder, DockerSandboxExecutor executor, AppProperties appProperties) {
        super(scaffolder, executor, appProperties);
    }

    @Override
    public TestType getType() {
        return TestType.CAJA_GRIS;
    }
}
