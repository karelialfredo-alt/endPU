package mx.edu.itshuauchinango.javatestlab.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import mx.edu.itshuauchinango.javatestlab.orchestration.TestOrchestrationService;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestResultResponse;
import mx.edu.itshuauchinango.javatestlab.web.dto.TestRunRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas del controlador: usa MockMvc en modo "standalone" (sin levantar todo el
 * contexto de Spring) con el orquestador simulado (Mockito), para verificar el contrato
 * HTTP del endpoint sin depender de Docker ni de la API de Gemini.
 */
class TestRunControllerTest {

    private MockMvc mockMvc;
    private TestOrchestrationService orchestrationService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        orchestrationService = mock(TestOrchestrationService.class);
        TestRunController controller = new TestRunController(orchestrationService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setValidator(new LocalValidatorFactoryBean())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void devuelveElInformeQueProduceElOrquestador() throws Exception {
        when(orchestrationService.run(anyString(), anyList(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(
                        TestResultResponse.ok("POSITIVA"),
                        TestResultResponse.failed("LIMITE", "Se esperaba 5 y se obtuvo 4")));

        String body = objectMapper.writeValueAsString(new TestRunRequest(
                "public class Foo {}", List.of("POSITIVA", "LIMITE"), null));

        mockMvc.perform(post("/api/tests/run").contentType("application/json").content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("POSITIVA"))
                .andExpect(jsonPath("$[0].status").value("OK"))
                .andExpect(jsonPath("$[1].type").value("LIMITE"))
                .andExpect(jsonPath("$[1].status").value("FAILED"))
                .andExpect(jsonPath("$[1].explanation").value("Se esperaba 5 y se obtuvo 4"));
    }

    @Test
    void rechazaPeticionConCodigoVacio() throws Exception {
        String body = """
                { "code": "", "tests": ["POSITIVA"] }
                """;

        mockMvc.perform(post("/api/tests/run").contentType("application/json").content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rechazaPeticionSinNingunTipoDePruebaSeleccionado() throws Exception {
        String body = """
                { "code": "public class Foo {}", "tests": [] }
                """;

        mockMvc.perform(post("/api/tests/run").contentType("application/json").content(body))
                .andExpect(status().isBadRequest());
    }
}
