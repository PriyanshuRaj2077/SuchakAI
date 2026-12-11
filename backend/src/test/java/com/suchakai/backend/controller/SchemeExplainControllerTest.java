package com.suchakai.backend.controller;

import com.suchakai.backend.client.GeminiClient;
import com.suchakai.backend.entity.SchemeEntity;
import com.suchakai.backend.repository.ExplanationCacheRepository;
import com.suchakai.backend.repository.SchemeRepository;
import com.suchakai.backend.service.SchemeExplanationService;
import com.suchakai.backend.service.SchemeMatchingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.web.client.RestClientAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SchemeExplainController.class)
@Import({SchemeExplanationService.class, SchemeMatchingService.class, GeminiClient.class, GlobalExceptionHandler.class, RestClientAutoConfiguration.class})
class SchemeExplainControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SchemeRepository schemeRepository;

    @MockitoBean
    private ExplanationCacheRepository explanationCacheRepository;

    @Test
    void explainsByPathIdAndSlugAndBodyEndpoint() throws Exception {
        SchemeEntity entity = sampleScheme();
        when(schemeRepository.findByIdOrSlug("pm-kisan-01", "pm-kisan-01")).thenReturn(Optional.of(entity));
        when(schemeRepository.findByIdOrSlug("pm-kisan-samman-nidhi", "pm-kisan-samman-nidhi"))
                .thenReturn(Optional.of(entity));
        when(explanationCacheRepository.findByCacheKey(any())).thenReturn(Optional.empty());

        String profileJson = """
                {
                  "name": "Ramesh",
                  "age": 42,
                  "gender": "male",
                  "state": "Maharashtra",
                  "category": "General",
                  "occupation": "farmer",
                  "annualIncome": 120000
                }
                """;

        mockMvc.perform(post("/api/schemes/pm-kisan-samman-nidhi/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"profile\":" + profileJson + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.schemeId").value("pm-kisan-01"))
                .andExpect(jsonPath("$.schemeName").value("PM-KISAN"))
                .andExpect(jsonPath("$.explanation.source").value("rule_fallback"))
                .andExpect(jsonPath("$.explanation.summary").isNotEmpty());

        mockMvc.perform(post("/api/gemini/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"schemeId\":\"pm-kisan-01\",\"profile\":" + profileJson + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.schemeId").value("pm-kisan-01"))
                .andExpect(jsonPath("$.explanation.nextSteps").isArray());
    }

    @Test
    void returns400And404MatchingNextJsContracts() throws Exception {
        when(schemeRepository.findByIdOrSlug("unknown", "unknown")).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/schemes/unknown/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"profile\":{\"state\":\"Maharashtra\",\"age\":25}}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Scheme not found"));

        mockMvc.perform(post("/api/schemes/pm-kisan-01/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("User profile is required"));

        mockMvc.perform(post("/api/gemini/explain")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"schemeId\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Scheme ID and citizen profile are required."));
    }

    private SchemeEntity sampleScheme() {
        SchemeEntity entity = new SchemeEntity();
        entity.setId("pm-kisan-01");
        entity.setSlug("pm-kisan-samman-nidhi");
        entity.setName("PM-KISAN");
        entity.setMinistry("Ministry of Agriculture");
        entity.setLevel("central");
        entity.setCategoryTag("Agriculture & Rural");
        entity.setDescription("Income support");
        entity.setWhoIsItFor("Farmers");
        entity.setAgeMin(18);
        entity.setGenderRequirement("all");
        entity.setIncomeMax(1000000);
        entity.setCategories(List.of("All"));
        entity.setOccupations(List.of("farmer"));
        entity.setEligibilityRaw("Landholding farmers");
        entity.setBenefits(List.of("₹6,000/yr"));
        entity.setBenefitType("cash");
        entity.setRequiredDocuments(List.of("Aadhaar Card", "Land Records"));
        entity.setApplicationMode("online");
        entity.setApplicationProcedure(List.of("Apply online"));
        entity.setOfficialUrl("https://pmkisan.gov.in/");
        entity.setPortalName("PM-KISAN Portal");
        entity.setStatus("active");
        entity.setLastVerifiedDate(LocalDate.of(2026, 8, 15));
        return entity;
    }
}
