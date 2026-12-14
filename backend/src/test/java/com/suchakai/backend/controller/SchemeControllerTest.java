package com.suchakai.backend.controller;

import com.suchakai.backend.entity.SchemeEntity;
import com.suchakai.backend.repository.SchemeRepository;
import com.suchakai.backend.service.SchemeCatalogService;
import com.suchakai.backend.service.SchemeMatchingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SchemeController.class)
@Import({SchemeCatalogService.class, SchemeMatchingService.class, GlobalExceptionHandler.class})
class SchemeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SchemeMatchingService schemeMatchingService;

    @MockitoBean
    private SchemeRepository schemeRepository;

    @BeforeEach
    void setUp() {
        schemeMatchingService.clearCache();
    }

    @Test
    void listsActiveSchemesWithFiltersAndReusesCache() throws Exception {
        SchemeEntity pmKisan = schemeEntity(
                "pm-kisan-01", "pm-kisan-samman-nidhi", "PM-KISAN",
                "Ministry of Agriculture", "central", null,
                "Agriculture & Rural", "active", true
        );
        SchemeEntity mahadbt = schemeEntity(
                "mahadbt-obc-10", "mahadbt-post-matric-obc", "MahaDBT OBC Scholarship",
                "Social Justice Dept", "state", "Maharashtra",
                "Education & Learning", "active", false
        );
        SchemeEntity expiredScheme = schemeEntity(
                "old-scheme-99", "old-expired-scheme", "Old Expired Scheme",
                "Ministry of Finance", "central", null,
                "Business & Entrepreneurship", "expired", false
        );

        when(schemeRepository.findAll()).thenReturn(List.of(pmKisan, mahadbt, expiredScheme));

        // 1. All active schemes (excludes expired)
        mockMvc.perform(get("/api/schemes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value("pm-kisan-01"))
                .andExpect(jsonPath("$[0].slug").value("pm-kisan-samman-nidhi"))
                .andExpect(jsonPath("$[0].eligibility.rawText").value("Eligibility text"))
                .andExpect(jsonPath("$[0].isPopular").value(true));

        // 2. Filter by state + level + category
        mockMvc.perform(get("/api/schemes")
                        .param("state", "Maharashtra")
                        .param("level", "state")
                        .param("category", "Education & Learning"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value("mahadbt-obc-10"));

        // 3. Filter by q + popular=true
        mockMvc.perform(get("/api/schemes")
                        .param("q", "agriculture")
                        .param("popular", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value("pm-kisan-01"));

        // 4. Detail lookup hits warm cache by slug without extra DB call
        mockMvc.perform(get("/api/schemes/mahadbt-post-matric-obc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("mahadbt-obc-10"))
                .andExpect(jsonPath("$.state").value("Maharashtra"));

        verify(schemeRepository, times(1)).findAll();
    }

    @Test
    void getsSchemeByIdOrSlugFromRepositoryOnColdCacheAndReturns404WhenMissing() throws Exception {
        SchemeEntity pmKisan = schemeEntity(
                "pm-kisan-01", "pm-kisan-samman-nidhi", "PM-KISAN",
                "Ministry of Agriculture", "central", null,
                "Agriculture & Rural", "active", true
        );

        when(schemeRepository.findByIdOrSlug("pm-kisan-samman-nidhi", "pm-kisan-samman-nidhi"))
                .thenReturn(Optional.of(pmKisan));
        when(schemeRepository.findByIdOrSlug("missing-id", "missing-id"))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/schemes/pm-kisan-samman-nidhi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("pm-kisan-01"))
                .andExpect(jsonPath("$.name").value("PM-KISAN"))
                .andExpect(jsonPath("$.portalName").value("Official Portal"));

        mockMvc.perform(get("/api/schemes/missing-id"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Scheme not found"));
    }

    private SchemeEntity schemeEntity(
            String id, String slug, String name, String ministry,
            String level, String state, String categoryTag,
            String status, boolean popular
    ) {
        SchemeEntity entity = new SchemeEntity();
        entity.setId(id);
        entity.setSlug(slug);
        entity.setName(name);
        entity.setMinistry(ministry);
        entity.setLevel(level);
        entity.setState(state);
        entity.setCategoryTag(categoryTag);
        entity.setDescription("Description for " + name);
        entity.setWhoIsItFor("Eligible Indian citizens");
        entity.setAgeMin(18);
        entity.setGenderRequirement("all");
        entity.setCategories(List.of("All"));
        entity.setOccupations(List.of("farmer", "student"));
        entity.setEligibilityRaw("Eligibility text");
        entity.setBenefits(List.of("Direct financial support"));
        entity.setBenefitAmount("₹6,000 / year");
        entity.setBenefitType("cash");
        entity.setRequiredDocuments(List.of("Aadhaar Card"));
        entity.setApplicationMode("online");
        entity.setApplicationProcedure(List.of("Register online"));
        entity.setOfficialUrl("https://example.gov.in/");
        entity.setPortalName("Official Portal");
        entity.setDeadline("Ongoing");
        entity.setStatus(status);
        entity.setLastVerifiedDate(LocalDate.of(2026, 8, 15));
        entity.setIsPopular(popular);
        return entity;
    }
}
