package mx.edu.itshuauchinango.javatestlab.web.dto;

/**
 * Los tipos de prueba que la interfaz permite seleccionar. El código que viaja en el
 * JSON (campo "tests") es el nombre del enum (ej. "LIMITE", "CAJA_BLANCA"); "label" es
 * solo para mensajes legibles en explicaciones y logs.
 */
public enum TestType {

    // --- Los 9 originales ---
    LIMITE("Límite"),
    CAJA_NEGRA("Caja negra"),
    CAJA_GRIS("Caja gris"),
    CAJA_BLANCA("Caja blanca"),
    FALSO_POSITIVO("Falso positivo"),
    EXCEPCION("Excepción"),
    MUTATION("Mutation test"),
    ESTADO("Estado"),
    POSITIVA("Positiva"),

    // --- 20 tipos adicionales ---
    NEGATIVA("Negativa"),
    CONCURRENCIA("Concurrencia"),
    RENDIMIENTO("Rendimiento"),
    IDEMPOTENCIA("Idempotencia"),
    NULABILIDAD("Nulabilidad"),
    IGUALDAD("Igualdad"),
    INMUTABILIDAD("Inmutabilidad"),
    REGRESION("Regresión"),
    GENERICOS("Genéricos"),
    INTERNACIONALIZACION("Internacionalización"),
    SEGURIDAD("Seguridad básica"),
    CONTRATO_INTERFAZ("Contrato de interfaz"),
    PROPIEDADES("Basada en propiedades"),
    PRECISION_NUMERICA("Precisión numérica"),
    COMPARABILIDAD("Comparabilidad"),
    GESTION_RECURSOS("Gestión de recursos"),
    VALORES_DEFECTO("Valores por defecto"),
    ENCADENAMIENTO("Encadenamiento fluido"),
    DOCUMENTACION("Documentación vs. comportamiento"),
    CASOS_COMBINADOS("Casos combinados");

    private final String label;

    TestType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
