package com.resumematch.api;

import java.io.IOException;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Padroes das vagas e marcacoes sao do dono da maquina, nao de quem usa.
 *
 * Com resumematch.admin.token definido, essas rotas exigem o cabecalho
 * X-Admin-Token igual ao token. Sem token, so respondem a quem chama da
 * propria maquina (127.0.0.1 ou ::1). Atras de proxy reverso todo mundo
 * parece vir de 127.0.0.1, entao ali o token e obrigatorio.
 */
@Component
public class AdminAccessFilter extends OncePerRequestFilter {

    static final String HEADER = "X-Admin-Token";

    private final byte[] token;

    public AdminAccessFilter(@Value("${resumematch.admin.token:}") String token) {
        this.token = token.isBlank() ? null : token.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return !(path.equals("/api/patterns") || path.startsWith("/api/feedback"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        if (allowed(request)) {
            chain.doFilter(request, response);
            return;
        }
        ProblemResponses.write(response, HttpServletResponse.SC_FORBIDDEN, "Forbidden",
                "Esta rota e so do dono do servidor.");
    }

    private boolean allowed(HttpServletRequest request) {
        if (token != null) {
            String sent = request.getHeader(HEADER);
            return sent != null && MessageDigest.isEqual(token, sent.getBytes(StandardCharsets.UTF_8));
        }
        try {
            return InetAddress.getByName(request.getRemoteAddr()).isLoopbackAddress();
        } catch (IOException e) {
            return false;
        }
    }
}
