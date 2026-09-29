package sandbox;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Ver Warmup.java: solo existe para precargar dependencias en la imagen del sandbox. */
class WarmupTest {

    private final Warmup warmup = new Warmup();

    @Test
    void negativoDevuelveMenosUno() {
        assertEquals(-1, warmup.clasificar(-5));
    }

    @Test
    void ceroDevuelveCero() {
        assertEquals(0, warmup.clasificar(0));
    }

    @Test
    void positivoDevuelveUno() {
        assertEquals(1, warmup.clasificar(5));
    }
}
