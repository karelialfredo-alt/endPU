/**
 * Fragmento de ejemplo CON UN ERROR INTENCIONAL, pensado para pegar tal cual en la
 * aplicación y demostrar que el informe detecta fallas reales (no solo "pruebas verdes").
 *
 * El error está en dividir(): cuando el divisor es negativo, la condición de validación
 * NO lo rechaza (solo rechaza cero), y además promedio() usa una división entera cuando
 * debería usar punto flotante, perdiendo precisión.
 *
 * Pruebas esperadas que deberían FALLAR con este código:
 *  - "Excepción": dividir(10, -2) no lanza IllegalArgumentException aunque el enunciado
 *    de negocio de esta clase indica que los divisores negativos no están permitidos.
 *  - "Límite": promedio(new int[]{1, 2}) debería devolver 1.5 y devuelve 1.0 (división entera).
 *  - "Falso positivo": al introducir el defecto conocido (invertir el operador de la validación
 *    de cero en dividir), las pruebas generadas para "Positiva" no deberían seguir pasando.
 */
public class CalculadoraConError {

    /**
     * Divide dos enteros. Regla de negocio: no se permiten divisores negativos ni cero.
     * BUG INTENCIONAL: solo valida divisor == 0, permitiendo divisores negativos.
     */
    public int dividir(int dividendo, int divisor) {
        if (divisor == 0) {
            throw new IllegalArgumentException("El divisor no puede ser cero");
        }
        // Debería también validar divisor < 0, pero no lo hace (defecto intencional).
        return dividendo / divisor;
    }

    /**
     * Calcula el promedio de un arreglo de enteros.
     * BUG INTENCIONAL: usa división entera en vez de punto flotante, perdiendo precisión
     * (por ejemplo, promedio({1,2}) da 1.0 en vez de 1.5).
     */
    public double promedio(int[] valores) {
        if (valores == null || valores.length == 0) {
            throw new IllegalArgumentException("El arreglo no puede ser nulo ni vacío");
        }
        int suma = 0;
        for (int valor : valores) {
            suma += valor;
        }
        return suma / valores.length; // debería ser (double) suma / valores.length
    }

    /**
     * Devuelve el mayor de dos enteros. Esta operación SÍ está correcta,
     * útil para contrastar filas "✅ OK" contra las filas "❌ FALLÓ" en el informe.
     */
    public int maximo(int a, int b) {
        return Math.max(a, b);
    }
}
