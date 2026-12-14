package com.suchakai.backend.controller;

import com.suchakai.backend.entity.SchemeEntity;
import com.suchakai.backend.repository.SchemeRepository;
import com.suchakai.backend.service.SchemeMatchingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SchemeMatchController.class)
@Import(SchemeMatchingService.class)
class SchemeMatchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SchemeRepository schemeRepository;

    @Test
    void returnsMatchResultsWithExactContract() throws Exception {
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
        entity.setRequiredDocuments(List.of("Aadhaar"));
        entity.setApplicationMode("online");
        entity.setApplicationProcedure(List.of("Apply online"));
        entity.setOfficialUrl("https://pmkisan.gov.in/");
        entity.setPortalName("PM-KISAN");
        entity.setStatus("active");
        entity.setLastVerifiedDate(LocalDate.of(2026, 8, 15));

        when(schemeRepository.findAll()).thenReturn(List.of(entity));

        mockMvc.perform(post("/api/schemes/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ramesh",
                                  "age": 42,
                                  "gender": "male",
                                  "state": "Uttar Pradesh",
                                  "category": "General",
                                  "occupation": "farmer",
                                  "education": "secondary",
                                  "annualIncome": 120000,
                                  "isRural": true,
                                  "hasDisability": false,
                                  "interests": ["Agriculture & Crop Subsidies"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAnalyzed").value(1))
                .andExpect(jsonPath("$.matchedCount").value(1))
                .andExpect(jsonPath("$.results[0].matchScore").value(92))
                .andExpect(jsonPath("$.results[0].isEligible").value(true))
                .andExpect(jsonPath("$.results[0].scheme.id").value("pm-kisan-01"))
                .andExpect(jsonPath("$.results[0].scheme.slug").value("pm-kisan-samman-nidhi"))
                .andExpect(jsonPath("$.results[0].scheme.ministry").value("Ministry of Agriculture"))
                .andExpect(jsonPath("$.results[0].scheme.eligibility.rawText").value("Landholding farmers"))
                .andExpect(jsonPath("$.results[0].scheme.benefits[0]").value("₹6,000/yr"))
                .andExpect(jsonPath("$.results[0].scheme.officialUrl").value("https://pmkisan.gov.in/"));
    }

    @Test
    void returns400WhenStateMissingOrAgeOutOfRange() throws Exception {
        mockMvc.perform(post("/api/schemes/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "age": 24,
                                  "state": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Valid user profile is required"));

        mockMvc.perform(post("/api/schemes/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "age": 150,
                                  "state": "Maharashtra"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Valid user profile is required"));
    }
}
