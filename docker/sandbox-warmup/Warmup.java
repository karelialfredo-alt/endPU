package sandbox;

/**
 * Clase trivial usada SOLO para precargar el repositorio local (.m2) de la imagen del
 * sandbox: al correr "mvn test jacoco:report" y "mvn org.pitest:pitest-maven:mutationCoverage"
 * contra esta clase durante el build de la imagen (con acceso a red), Maven descarga
 * exactamente lo que esos mismos comandos necesitarán después, en tiempo de ejecución,
 * cuando corran en modo offline (-o) dentro del contenedor aislado. Tiene una rama simple
 * para que JaCoCo y PIT tengan algo real que instrumentar/mutar.
 */
public class Warmup {

    public int clasificar(int valor) {
        if (valor < 0) {
            return -1;
        } else if (valor == 0) {
            return 0;
        }
        return 1;
    }
}
