package com.resumematch.api;

import java.io.IOException;
import java.util.concurrent.Semaphore;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Freios das rotas de analise, que sao as caras (leem PDF e varrem texto).
 *
 * - limite de analises por minuto para cada IP;
 * - limite de analises rodando ao mesmo tempo no servidor;
 * - na rota de texto, o corpo JSON precisa declarar o tamanho e caber no
 *   teto antes de ser lido para a memoria.
 */
@Component
public class AnalysisLimitFilter extends OncePerRequestFilter {

    private final RateLimiter rateLimiter;
    private final Semaphore running;
    private final long maxTextBytes;

    public AnalysisLimitFilter(
            @Value("${resumematch.limits.analyses-per-minute:20}") int perMinute,
            @Value("${resumematch.limits.max-concurrent:4}") int maxConcurrent,
            @Value("${resumematch.limits.max-text-bytes:1048576}") long maxTextBytes) {
        this.rateLimiter = new RateLimiter(perMinute, System::currentTimeMillis);
        this.running = new Semaphore(maxConcurrent);
        this.maxTextBytes = maxTextBytes;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equals(request.getMethod()) || !path(request).startsWith("/api/analyze");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        if (path(request).equals("/api/analyze/text")) {
            long length = request.getContentLengthLong();
            if (length < 0) {
                ProblemResponses.write(response, HttpServletResponse.SC_LENGTH_REQUIRED,
                        "Length Required", "Envie o cabecalho Content-Length.");
                return;
            }
            if (length > maxTextBytes) {
                ProblemResponses.write(response, HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE,
                        "Payload Too Large", "O texto enviado passa de " + maxTextBytes + " bytes.");
                return;
            }
        }
        if (!rateLimiter.tryAcquire(request.getRemoteAddr())) {
            ProblemResponses.write(response, 429, "Too Many Requests",
                    "Muitas analises em pouco tempo. Tente de novo em um minuto.");
            return;
        }
        if (!running.tryAcquire()) {
            ProblemResponses.write(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "Service Unavailable", "O servidor esta ocupado com outras analises. Tente de novo.");
            return;
        }
        try {
            chain.doFilter(request, response);
        } finally {
            running.release();
        }
    }

    private static String path(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }
}
