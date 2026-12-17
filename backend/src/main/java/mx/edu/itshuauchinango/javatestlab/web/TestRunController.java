package mx.edu.itshuauchinango.javatestlab.web;

import jakarta.validation.Valid;
import mx.edu.itshuauchinango.javatestlab.orchestration.TestOrchestrationService;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestResultResponse;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestRunRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Único endpoint público de la API: recibe un fragmento de código Java y los tipos de
 * prueba seleccionados, y devuelve el informe con el resultado REAL de ejecutarlos.
 */
@RestController
public class TestRunController {

    private final TestOrchestrationService orchestrationService;

    public TestRunController(TestOrchestrationService orchestrationService) {
        this.orchestrationService = orchestrationService;
    }

    @PostMapping("/api/tests/run")
    public List<TestResultResponse> run(@Valid @RequestBody TestRunRequest request) {
        return orchestrationService.run(request.code(), request.tests(), request.previousCode());
    }
}
