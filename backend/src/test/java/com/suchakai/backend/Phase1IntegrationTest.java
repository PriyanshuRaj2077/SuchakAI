package com.suchakai.backend;

import com.suchakai.backend.repository.ExplanationCacheRepository;
import com.suchakai.backend.repository.SchemeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration,org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration",
        "app.cors.allowed-origins=http://localhost:3000, https://suchakai.vercel.app"
})
@AutoConfigureMockMvc
class Phase1IntegrationTest {

    @MockitoBean
    private SchemeRepository schemeRepository;

    @MockitoBean
    private ExplanationCacheRepository explanationCacheRepository;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthEndpointReturnsOk() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void corsAllowsConfiguredOriginsAndMethods() throws Exception {
        mockMvc.perform(options("/api/health")
                        .header("Origin", "https://suchakai.vercel.app")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Content-Type, Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://suchakai.vercel.app"));
    }

    @Test
    void corsRejectsUnknownOrigin() throws Exception {
        mockMvc.perform(options("/api/health")
                        .header("Origin", "https://evil.example.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }

    @Test
    void healthEndpointIsNotRateLimited() throws Exception {
        for (int i = 0; i < 35; i++) {
            mockMvc.perform(get("/api/health")
                            .header("X-Forwarded-For", "198.51.100.10"))
                    .andExpect(status().isOk());
        }
    }
}
