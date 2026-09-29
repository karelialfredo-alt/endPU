package mx.edu.itshuauchinango.javatestlab.mutation;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Introduce un defecto conocido y determinista en el código del usuario, a nivel de
 * código fuente. Se usa exclusivamente para el tipo de prueba "Falso positivo": las
 * pruebas generadas deben dejar de pasar contra esta versión mutada; si siguen en verde,
 * significa que no estaban verificando comportamiento real.
 *
 * Es intencionalmente simple (no es un motor de mutación completo como PIT, que ya se usa
 * para el tipo "Mutation test"): basta con UNA mutación reproducible por ejecución.
 * Se intentan, en orden, dos estrategias:
 *   1) Invertir el primer operador relacional/de igualdad que aparezca en el código.
 *   2) Si no hay ninguno, alterar en ±1 el primer literal numérico entero encontrado
 *      (mutación "off-by-one").
 */
@Component
public class KnownDefectMutator {

    // Orden importante: los operadores de 2 caracteres deben probarse antes que los de 1,
    // para no partir "<=" en "<" seguido de un "=" suelto.
    private static final Map<String, String> INVERSIONES = new LinkedHashMap<>();
    static {
        INVERSIONES.put("<=", "<");
        INVERSIONES.put(">=", ">");
        INVERSIONES.put("==", "!=");
        INVERSIONES.put("!=", "==");
        INVERSIONES.put("<", "<=");
        INVERSIONES.put(">", ">=");
    }

    private static final Pattern OPERADOR = Pattern.compile("<=|>=|==|!=|<|>");
    private static final Pattern LITERAL_ENTERO = Pattern.compile("(?<![\\w.])(\\d+)(?![\\w.])");

    public record ResultadoMutacion(String codigoMutado, String descripcion) {
    }

    /**
     * @throws IllegalStateException si no se encontró ningún punto mutable en el código
     *                                (ej. una clase sin comparaciones ni literales numéricos).
     */
    public ResultadoMutacion mutar(String codigoOriginal) {
        var porOperador = mutarPrimerOperador(codigoOriginal);
        if (porOperador.isPresent()) {
            return porOperador.get();
        }
        var porLiteral = mutarPrimerLiteralEntero(codigoOriginal);
        if (porLiteral.isPresent()) {
            return porLiteral.get();
        }
        throw new IllegalStateException(
                "No se encontró ningún operador de comparación ni literal numérico en el código " +
                        "para introducir un defecto conocido; no es posible ejecutar la prueba de falso positivo.");
    }

    private java.util.Optional<ResultadoMutacion> mutarPrimerOperador(String codigo) {
        Matcher matcher = OPERADOR.matcher(codigo);
        if (!matcher.find()) {
            return java.util.Optional.empty();
        }
        String original = matcher.group();
        String reemplazo = INVERSIONES.get(original);
        String mutado = codigo.substring(0, matcher.start()) + reemplazo + codigo.substring(matcher.end());
        String descripcion = "Se invirtió el operador \"%s\" por \"%s\" en la posición %d del código."
                .formatted(original, reemplazo, matcher.start());
        return java.util.Optional.of(new ResultadoMutacion(mutado, descripcion));
    }

    private java.util.Optional<ResultadoMutacion> mutarPrimerLiteralEntero(String codigo) {
        Matcher matcher = LITERAL_ENTERO.matcher(codigo);
        if (!matcher.find()) {
            return java.util.Optional.empty();
        }
        int valorOriginal = Integer.parseInt(matcher.group());
        int valorMutado = valorOriginal + 1;
        String mutado = codigo.substring(0, matcher.start()) + valorMutado + codigo.substring(matcher.end());
        String descripcion = "Se cambió el literal numérico %d por %d (off-by-one) en la posición %d del código."
                .formatted(valorOriginal, valorMutado, matcher.start());
        return java.util.Optional.of(new ResultadoMutacion(mutado, descripcion));
    }
}
