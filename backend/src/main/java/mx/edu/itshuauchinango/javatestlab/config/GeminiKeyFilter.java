package mx.edu.itshuauchinango.javatestlab.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Lee la clave de Gemini que manda el usuario en la cabecera X-Gemini-Key y la deja
 * disponible mientras se atiende la peticion. Siempre la borra al terminar.
 */
@Component
public class GeminiKeyFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Gemini-Key";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String clave = request.getHeader(HEADER);
        try {
            GeminiKeyContext.set(clave == null ? null : clave.trim());
            chain.doFilter(request, response);
        } finally {
            GeminiKeyContext.clear();
        }
    }
}