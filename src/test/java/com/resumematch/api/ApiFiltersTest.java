package com.resumematch.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class ApiFiltersTest {

    @Test
    void padroesSoRespondemParaAPropriaMaquinaSemToken() throws Exception {
        AdminAccessFilter filter = new AdminAccessFilter("");

        assertThat(run(filter, get("/api/patterns", "127.0.0.1"))).isEqualTo(200);
        assertThat(run(filter, get("/api/patterns", "203.0.113.7"))).isEqualTo(403);
        assertThat(run(filter, get("/api/feedback/summary", "203.0.113.7"))).isEqualTo(403);
        assertThat(run(filter, get("/api/health", "203.0.113.7"))).isEqualTo(200);
    }

    @Test
    void comTokenExigeOCabecalhoMesmoDaPropriaMaquina() throws Exception {
        AdminAccessFilter filter = new AdminAccessFilter("segredo");

        assertThat(run(filter, get("/api/patterns", "127.0.0.1"))).isEqualTo(403);
        MockHttpServletRequest withToken = get("/api/patterns", "203.0.113.7");
        withToken.addHeader(AdminAccessFilter.HEADER, "segredo");
        assertThat(run(filter, withToken)).isEqualTo(200);
    }

    @Test
    void textoGrandeOuSemTamanhoNemChegaNoController() throws Exception {
        AnalysisLimitFilter filter = new AnalysisLimitFilter(100, 4, 10);

        MockHttpServletRequest big = post("/api/analyze/text");
        big.setContent(new byte[11]);
        assertThat(run(filter, big)).isEqualTo(413);

        MockHttpServletRequest noLength = post("/api/analyze/text");
        assertThat(run(filter, noLength)).isEqualTo(411);

        MockHttpServletRequest ok = post("/api/analyze/text");
        ok.setContent(new byte[10]);
        assertThat(run(filter, ok)).isEqualTo(200);
    }

    @Test
    void barraAnalisesDemaisDoMesmoIp() throws Exception {
        AnalysisLimitFilter filter = new AnalysisLimitFilter(1, 4, 1_000);

        assertThat(run(filter, post("/api/analyze"))).isEqualTo(200);
        assertThat(run(filter, post("/api/analyze"))).isEqualTo(429);
    }

    private static int run(jakarta.servlet.Filter filter, MockHttpServletRequest request) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response.getStatus();
    }

    private static MockHttpServletRequest get(String uri, String remoteAddr) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        request.setRemoteAddr(remoteAddr);
        return request;
    }

    private static MockHttpServletRequest post(String uri) {
        return new MockHttpServletRequest("POST", uri);
    }
}
