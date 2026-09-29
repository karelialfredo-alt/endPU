package mx.edu.itshuauchinango.javatestlab.generation.prompt;

import mx.edu.itshuauchinango.javatestlab.web.dto.TestType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TestGenerationPromptBuilderTest {

    private final TestGenerationPromptBuilder promptBuilder = new TestGenerationPromptBuilder();

    @Test
    void elPromptDeSistemaExplicaElFormatoConDelimitadoresYElPaqueteSandbox() {
        String prompt = promptBuilder.buildSystemPrompt();

        assertThat(prompt)
                .contains("package sandbox;")
                .contains("<<<TEST")
                .contains("<<<FIN>>>")
                .doesNotContain("JSON"); // ya no se le pide JSON, ver bug corregido con Gemini
    }

    @Test
    void elPromptDeUsuarioIncluyeUnaDefinicionParaCadaUnoDeLos29Tipos() {
        // Si alguien agrega un TestType nuevo sin agregar su definición al mapa
        // DEFINICIONES, Map.get() devuelve null y StringBuilder lo imprime como el texto
        // literal "null" justo después de "): " — esta prueba detecta ese olvido. No se
        // busca la palabra "null" en cualquier parte del texto porque la definición de
        // LIMITE la menciona legítimamente como valor frontera real.
        String prompt = promptBuilder.buildUserPrompt("public class Foo {}", "Foo", List.of(TestType.values()));

        assertThat(prompt).doesNotContain("): null");
        for (TestType tipo : TestType.values()) {
            assertThat(prompt).as("debe mencionar el tipo %s", tipo).contains(tipo.name());
        }
    }

    @Test
    void elPromptDeUsuarioSoloIncluyeLosTiposSolicitadosNoTodos() {
        String prompt = promptBuilder.buildUserPrompt("public class Foo {}", "Foo", List.of(TestType.POSITIVA));

        assertThat(prompt).contains("POSITIVA");
        assertThat(prompt).doesNotContain("CAJA_BLANCA").doesNotContain("MUTATION");
    }

    @Test
    void elPromptDeUsuarioNormalizaElCodigoAlPaqueteSandbox() {
        String prompt = promptBuilder.buildUserPrompt(
                "package com.otraempresa;\npublic class Foo {}", "Foo", List.of(TestType.POSITIVA));

        assertThat(prompt).contains("package sandbox;");
        assertThat(prompt).doesNotContain("com.otraempresa");
    }

    @Test
    void elPromptDeUsuarioMencionaElNombrePublicoDeLaClase() {
        String prompt = promptBuilder.buildUserPrompt("public class Calculadora {}", "Calculadora", List.of(TestType.POSITIVA));

        assertThat(prompt).contains("Calculadora");
    }
}
