package mx.edu.itshuauchinango.javatestlab.generation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;

public final class GeminiRetryHelper {

    private static final Logger log = LoggerFactory.getLogger(GeminiRetryHelper.class);

    @FunctionalInterface
    public interface CheckedSupplier<T> {
        T get() throws Exception;
    }

    private GeminiRetryHelper() {
    }

    public static <T> T executeWithBackoff(
            CheckedSupplier<T> action,
            Predicate<Exception> isRetryable,
            int maxAttempts,
            long initialDelayMs,
            long maxDelayMs) throws Exception {

        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts debe ser al menos 1");
        }

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return action.get();
            } catch (Exception ex) {
                if (attempt == maxAttempts || !isRetryable.test(ex)) {
                    throw ex;
                }

                long exponentialDelay = (long) (initialDelayMs * Math.pow(2, attempt - 1));
                long baseDelay = Math.min(maxDelayMs, exponentialDelay);
                long jitterMs = ThreadLocalRandom.current().nextLong(250, 750);
                long sleepMs = baseDelay + jitterMs;

                log.warn("Gemini respondió con error transitorio (intento {}/{}). Reintentando en {} ms...",
                        attempt, maxAttempts, sleepMs);

                try {
                    Thread.sleep(sleepMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Reintento interrumpido", ie);
                }
            }
        }

        throw new IllegalStateException("No se pudo completar la ejecución tras " + maxAttempts + " intentos");
    }
}