package com.suchakai.backend.service;

import com.suchakai.backend.client.GeminiClient;
import com.suchakai.backend.dto.ChatRequestDto;
import com.suchakai.backend.dto.ChatResponseDto;
import com.suchakai.backend.dto.UserProfileDto;
import com.suchakai.backend.entity.SchemeEntity;
import com.suchakai.backend.repository.SchemeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ChatServiceTest {

    @Test
    void sendsSystemInstructionAndCapsConversationHistoryAt20Messages() {
        SchemeRepository schemeRepo = mock(SchemeRepository.class);
        SchemeEntity entity = new SchemeEntity();
        entity.setId("pm-kisan-01");
        entity.setSlug("pm-kisan");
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
        entity.setEligibilityRaw("Farmers");
        entity.setBenefits(List.of("₹6,000/yr"));
        entity.setBenefitType("cash");
        entity.setRequiredDocuments(List.of("Aadhaar"));
        entity.setApplicationMode("online");
        entity.setApplicationProcedure(List.of("Apply"));
        entity.setOfficialUrl("https://pmkisan.gov.in/");
        entity.setPortalName("PM-KISAN");
        entity.setStatus("active");
        entity.setLastVerifiedDate(LocalDate.of(2026, 8, 15));
        when(schemeRepo.findAll()).thenReturn(List.of(entity));

        SchemeMatchingService matchingService = new SchemeMatchingService(schemeRepo);
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient geminiClient = new GeminiClient(builder, "test-key", "https://generativelanguage.googleapis.com");
        ChatService chatService = new ChatService(matchingService, geminiClient);

        UserProfileDto profile = new UserProfileDto();
        profile.setName("Ramesh");
        profile.setAge(42);
        profile.setGender("male");
        profile.setState("Uttar Pradesh");
        profile.setCategory("General");
        profile.setOccupation("farmer");
        profile.setEducation("secondary");
        profile.setAnnualIncome(120000);
        profile.setInterests(List.of("Agriculture & Crop Subsidies"));

        for (int i = 1; i <= 12; i++) {
            server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent"))
                    .andExpect(content().string(containsString("systemInstruction")))
                    .andExpect(content().string(containsString("Question " + i)))
                    .andRespond(withSuccess("""
                            {
                              "candidates": [
                                { "content": { "parts": [ { "text": "Answer %d" } ] } }
                              ]
                            }
                            """.formatted(i), MediaType.APPLICATION_JSON));
        }

        for (int i = 1; i <= 12; i++) {
            ChatResponseDto res = chatService.chat(new ChatRequestDto("Question " + i, profile, "conv-1"));
            assertThat(res.source()).isEqualTo("gemini");
            assertThat(res.response()).isEqualTo("Answer " + i);
        }

        List<GeminiClient.ChatTurn> history = chatService.getHistorySnapshot("conv-1");
        assertThat(history).hasSize(20);
        assertThat(history.get(0).content()).isEqualTo("Question 3");
        assertThat(history.get(19).content()).isEqualTo("Answer 12");
        server.verify();
    }
}
