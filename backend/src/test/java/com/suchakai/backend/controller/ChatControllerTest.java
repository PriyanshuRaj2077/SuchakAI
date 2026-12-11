package com.suchakai.backend.controller;

import com.suchakai.backend.client.GeminiClient;
import com.suchakai.backend.entity.SchemeEntity;
import com.suchakai.backend.repository.SchemeRepository;
import com.suchakai.backend.service.ChatService;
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

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatController.class)
@Import({ChatService.class, SchemeMatchingService.class, GeminiClient.class, GlobalExceptionHandler.class, RestClientAutoConfiguration.class})
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SchemeRepository schemeRepository;

    @Test
    void returnsRuleFallbackResponseAndEligibleSchemesWhenGeminiKeyMissing() throws Exception {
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
        entity.setBenefits(List.of("₹6,000 per year"));
        entity.setBenefitAmount("₹6,000 / year");
        entity.setBenefitType("cash");
        entity.setRequiredDocuments(List.of("Aadhaar Card", "Land Records"));
        entity.setApplicationMode("online");
        entity.setApplicationProcedure(List.of("Apply online"));
        entity.setOfficialUrl("https://pmkisan.gov.in/");
        entity.setPortalName("PM-KISAN Portal");
        entity.setStatus("active");
        entity.setLastVerifiedDate(LocalDate.of(2026, 8, 15));

        when(schemeRepository.findAll()).thenReturn(List.of(entity));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "Which schemes am I eligible for?",
                                  "conversationId": "chat_123",
                                  "profile": {
                                    "name": "Ramesh",
                                    "age": 42,
                                    "gender": "male",
                                    "state": "Uttar Pradesh",
                                    "category": "General",
                                    "occupation": "farmer",
                                    "education": "secondary",
                                    "annualIncome": 120000,
                                    "interests": ["Agriculture & Crop Subsidies"]
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("rule_fallback"))
                .andExpect(jsonPath("$.response").value(containsString("PM-KISAN")))
                .andExpect(jsonPath("$.schemes[0].name").value("PM-KISAN"))
                .andExpect(jsonPath("$.schemes[0].matchScore").value(92));
    }

    @Test
    void returns400WhenRequiredChatFieldsAreMissing() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Hello\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Message, profile, and conversationId are required"));
    }
}
