package com.suchakai.backend.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class RateLimitFilterTest {

    private RateLimitFilter filter;

    @BeforeEach
    void setUp() {
        filter = new RateLimitFilter(new ObjectMapper());
    }

    @Test
    void blocks31stRequestPerMinuteOnChatEndpoint() throws Exception {
        FilterChain chain = mock(FilterChain.class);

        for (int i = 0; i < 30; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/chat");
            req.addHeader("X-Forwarded-For", "203.0.113.5");
            MockHttpServletResponse res = new MockHttpServletResponse();

            filter.doFilter(req, res, chain);
            assertThat(res.getStatus()).isEqualTo(200);
        }

        MockHttpServletRequest limitedReq = new MockHttpServletRequest("POST", "/api/chat");
        limitedReq.addHeader("X-Forwarded-For", "203.0.113.5");
        MockHttpServletResponse limitedRes = new MockHttpServletResponse();

        filter.doFilter(limitedReq, limitedRes, chain);

        assertThat(limitedRes.getStatus()).isEqualTo(429);
        assertThat(limitedRes.getContentAsString())
                .contains("\"error\":\"Rate limit exceeded. Please try again shortly.\"");
        verify(chain, times(30)).doFilter(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void isolatesRateLimitBucketsByClientIpAndMatchesExplainRoutes() throws Exception {
        FilterChain chain = mock(FilterChain.class);

        for (int i = 0; i < 30; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/schemes/pm-kisan-01/explain");
            req.addHeader("X-Forwarded-For", "203.0.113.10");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, chain);
            assertThat(res.getStatus()).isEqualTo(200);
        }

        // 31st request from IP A on /api/gemini/explain shares the same IP bucket and is blocked
        MockHttpServletRequest blockedReq = new MockHttpServletRequest("POST", "/api/gemini/explain");
        blockedReq.addHeader("X-Forwarded-For", "203.0.113.10");
        MockHttpServletResponse blockedRes = new MockHttpServletResponse();
        filter.doFilter(blockedReq, blockedRes, chain);
        assertThat(blockedRes.getStatus()).isEqualTo(429);

        // Request from IP B succeeds
        MockHttpServletRequest otherIpReq = new MockHttpServletRequest("POST", "/api/schemes/pm-kisan-01/explain");
        otherIpReq.addHeader("X-Forwarded-For", "203.0.113.11");
        MockHttpServletResponse otherIpRes = new MockHttpServletResponse();
        filter.doFilter(otherIpReq, otherIpRes, chain);
        assertThat(otherIpRes.getStatus()).isEqualTo(200);
    }

    @Test
    void skipsOptionsPreflightRequests() throws Exception {
        FilterChain chain = mock(FilterChain.class);
        MockHttpServletRequest optionsReq = new MockHttpServletRequest("OPTIONS", "/api/chat");
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(optionsReq, res, chain);
        assertThat(res.getStatus()).isEqualTo(200);
        verify(chain, times(1)).doFilter(optionsReq, res);
    }
}
