package mx.edu.itshuauchinango.javatestlab.orchestration;

/**
 * Resultado, ya interpretado, de ejecutar UN tipo de prueba. Independiente de HTTP/JSON
 * (esa traducción la hace el controlador), para que las estrategias no dependan del
 * paquete web.
 */
public record TestOutcome(Status status, String explanation) {

    public enum Status { OK, FAILED, ERROR }

    public static TestOutcome ok() {
        return new TestOutcome(Status.OK, "");
    }

    public static TestOutcome failed(String explanation) {
        return new TestOutcome(Status.FAILED, explanation);
    }

    public static TestOutcome error(String explanation) {
        return new TestOutcome(Status.ERROR, explanation);
    }
}
