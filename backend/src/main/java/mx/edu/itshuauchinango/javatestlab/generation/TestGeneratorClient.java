package mx.edu.itshuauchinango.javatestlab.generation;

import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;

import java.util.List;

public interface TestGeneratorClient {

    GeneratedTestSuite generate(String userCode, String userClassName, List<TestType> requestedTypes);

    default GeneratedTestSuite generate(String userCode,
                                          String userClassName,
                                          List<TestType> requestedTypes,
                                          String adaptiveContext) {
        return generate(userCode, userClassName, requestedTypes);
    }
}
