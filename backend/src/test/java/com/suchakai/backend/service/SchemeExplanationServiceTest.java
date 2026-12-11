package com.suchakai.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.suchakai.backend.client.GeminiClient;
import com.suchakai.backend.dto.AIExplanationResultDto;
import com.suchakai.backend.dto.SchemeExplainResponseDto;
import com.suchakai.backend.dto.UserProfileDto;
import com.suchakai.backend.entity.ExplanationCacheEntity;
import com.suchakai.backend.entity.SchemeEntity;
import com.suchakai.backend.repository.ExplanationCacheRepository;
import com.suchakai.backend.repository.SchemeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SchemeExplanationServiceTest {

    private SchemeRepository schemeRepository;
    private ExplanationCacheRepository cacheRepository;
    private SchemeMatchingService matchingService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        schemeRepository = mock(SchemeRepository.class);
        cacheRepository = mock(ExplanationCacheRepository.class);
        matchingService = new SchemeMatchingService(schemeRepository);
        objectMapper = new ObjectMapper();
    }

    @Test
    void returnsFreshCachedExplanationWithoutCallingGemini() throws Exception {
        SchemeEntity scheme = sampleScheme();
        UserProfileDto profile = sampleProfile();
        String expectedKey = "pm-kisan-01_General_Maharashtra_farmer_2";

        AIExplanationResultDto cachedDto = new AIExplanationResultDto(
                "Cached summary",
                List.of("Matched 1"),
                List.of("Watchout 1"),
                List.of("Step 1"),
                "gemini"
        );
        ExplanationCacheEntity cachedEntity = new ExplanationCacheEntity();
        cachedEntity.setCacheKey(expectedKey);
        cachedEntity.setSchemeId("pm-kisan-01");
        cachedEntity.setExplanation(objectMapper.writeValueAsString(cachedDto));
        cachedEntity.setMatchScore(92);
        cachedEntity.setCreatedAt(OffsetDateTime.now().minusHours(2));

        when(schemeRepository.findByIdOrSlug("pm-kisan-01", "pm-kisan-01")).thenReturn(Optional.of(scheme));
        when(cacheRepository.findByCacheKey(expectedKey)).thenReturn(Optional.of(cachedEntity));

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient geminiClient = new GeminiClient(builder, "test-key", "https://generativelanguage.googleapis.com");
        SchemeExplanationService service = new SchemeExplanationService(
                schemeRepository, cacheRepository, matchingService, geminiClient, objectMapper);

        SchemeExplainResponseDto response = service.explainScheme("pm-kisan-01", profile, "Scheme not found");

        assertThat(response.explanation().summary()).isEqualTo("Cached summary");
        assertThat(response.explanation().source()).isEqualTo("gemini");
        verify(cacheRepository, never()).save(any());
        server.verify();
    }

    @Test
    void callsGeminiAndPersistsCacheWhenCacheExpired() {
        SchemeEntity scheme = sampleScheme();
        UserProfileDto profile = sampleProfile();
        String expectedKey = "pm-kisan-01_General_Maharashtra_farmer_2";

        ExplanationCacheEntity expiredEntity = new ExplanationCacheEntity();
        expiredEntity.setCacheKey(expectedKey);
        expiredEntity.setSchemeId("pm-kisan-01");
        expiredEntity.setExplanation("{\"summary\":\"Old\"}");
        expiredEntity.setMatchScore(80);
        expiredEntity.setCreatedAt(OffsetDateTime.now().minusHours(25));

        when(schemeRepository.findByIdOrSlug("pm-kisan-01", "pm-kisan-01")).thenReturn(Optional.of(scheme));
        when(cacheRepository.findByCacheKey(expectedKey)).thenReturn(Optional.of(expiredEntity));

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent"))
                .andRespond(withSuccess("""
                        {
                          "candidates": [
                            {
                              "content": {
                                "parts": [
                                  {
                                    "text": "{\\"summary\\":\\"Fresh Gemini summary\\",\\"matchedPoints\\":[\\"Farmer match\\"],\\"watchouts\\":[\\"Check Aadhaar\\"],\\"nextSteps\\":[\\"Visit pmkisan.gov.in\\"]}"
                                  }
                                ]
                              }
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        GeminiClient geminiClient = new GeminiClient(builder, "test-key", "https://generativelanguage.googleapis.com");
        SchemeExplanationService service = new SchemeExplanationService(
                schemeRepository, cacheRepository, matchingService, geminiClient, objectMapper);

        SchemeExplainResponseDto response = service.explainScheme("pm-kisan-01", profile, "Scheme not found");

        assertThat(response.explanation().summary()).isEqualTo("Fresh Gemini summary");
        assertThat(response.explanation().source()).isEqualTo("gemini");
        verify(cacheRepository).save(expiredEntity);
        server.verify();
    }

    @Test
    void fallsBackToDeterministicRulesWhenApiKeyIsBlank() {
        SchemeEntity scheme = sampleScheme();
        UserProfileDto profile = sampleProfile();

        when(schemeRepository.findByIdOrSlug("pm-kisan-01", "pm-kisan-01")).thenReturn(Optional.of(scheme));
        when(cacheRepository.findByCacheKey(any())).thenReturn(Optional.empty());

        GeminiClient geminiClient = new GeminiClient(RestClient.builder(), "", "https://generativelanguage.googleapis.com");
        SchemeExplanationService service = new SchemeExplanationService(
                schemeRepository, cacheRepository, matchingService, geminiClient, objectMapper);

        SchemeExplainResponseDto response = service.explainScheme("pm-kisan-01", profile, "Scheme not found");

        assertThat(response.explanation().source()).isEqualTo("rule_fallback");
        assertThat(response.explanation().matchedPoints())
                .anyMatch(p -> p.contains("Pan-India Central Scheme"))
                .anyMatch(p -> p.contains("Income Verified"));
        verify(cacheRepository, never()).save(any());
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
        entity.setWhoIsItFor("Landholding farmers");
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

    private UserProfileDto sampleProfile() {
        UserProfileDto profile = new UserProfileDto();
        profile.setName("Ramesh");
        profile.setAge(42);
        profile.setGender("male");
        profile.setState("Maharashtra");
        profile.setCategory("General");
        profile.setOccupation("farmer");
        profile.setEducation("secondary");
        profile.setAnnualIncome(120000);
        profile.setInterests(List.of("Agriculture & Crop Subsidies"));
        return profile;
    }
}
