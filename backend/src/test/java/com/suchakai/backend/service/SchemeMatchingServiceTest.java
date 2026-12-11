package com.suchakai.backend.service;

import com.suchakai.backend.dto.SchemeDto;
import com.suchakai.backend.dto.SchemeMatchResponseDto;
import com.suchakai.backend.dto.SchemeMatchResultDto;
import com.suchakai.backend.dto.UserProfileDto;
import com.suchakai.backend.entity.SchemeEntity;
import com.suchakai.backend.repository.SchemeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SchemeMatchingServiceTest {

    private SchemeRepository schemeRepository;
    private SchemeMatchingService service;

    @BeforeEach
    void setUp() {
        schemeRepository = mock(SchemeRepository.class);
        service = new SchemeMatchingService(schemeRepository);
    }

    @Test
    void matchesFarmerProfileWithExactScoringParity() {
        UserProfileDto ramesh = profile(
                "Ramesh Patel", 42, "male", "Uttar Pradesh", "General",
                "farmer", 120000, List.of("Agriculture & Crop Subsidies")
        );

        List<SchemeMatchResultDto> ranked = service.rankSchemesForProfile(sampleSchemes(), ramesh);

        assertThat(ranked).hasSize(4);
        SchemeMatchResultDto top = ranked.get(0);
        assertThat(top.getScheme().getId()).isEqualTo("pm-kisan-01");
        assertThat(top.isEligible()).isTrue();
        assertThat(top.getMatchScore()).isEqualTo(92);
        assertThat(top.getWhyItMatches())
                .isEqualTo("Strongly recommended based on your current role as farmer, annual income within ₹10.0L ceiling.");
        assertThat(top.getCautionNotes()).isNull();

        SchemeMatchResultDto ladli = ranked.stream()
                .filter(r -> r.getScheme().getId().equals("mp-ladli-behna-130"))
                .findFirst()
                .orElseThrow();
        assertThat(ladli.isEligible()).isFalse();
        assertThat(ladli.getMatchScore()).isEqualTo(38);
        assertThat(ladli.getCautionNotes()).contains(
                "Scheme is exclusive to residents of Madhya Pradesh, but your profile state is Uttar Pradesh.",
                "Designated exclusively for female beneficiaries."
        );
    }

    @Test
    void matchesStudentProfileWithExactScoringParity() {
        UserProfileDto priya = profile(
                "Priya Sharma", 20, "female", "Maharashtra", "SC",
                "student", 180000, List.of("Higher Education Scholarships")
        );

        List<SchemeMatchResultDto> ranked = service.rankSchemesForProfile(sampleSchemes(), priya);

        SchemeMatchResultDto postMatric = ranked.stream()
                .filter(r -> r.getScheme().getId().equals("post-matric-sc-02"))
                .findFirst()
                .orElseThrow();
        assertThat(postMatric.isEligible()).isTrue();
        assertThat(postMatric.getMatchScore()).isEqualTo(67);
        assertThat(postMatric.getWhyItMatches())
                .isEqualTo("Strongly recommended based on your belonging to SC category, current role as student, annual income within ₹2.5L ceiling.");
    }

    @Test
    void matchesEntrepreneurProfileAndCapsIneligibleHighRawScoreAt38() {
        UserProfileDto vikram = profile(
                "Vikram Rao", 35, "male", "Karnataka", "OBC",
                "entrepreneur", 450000, List.of("Small Business / Startup Loans")
        );

        List<SchemeMatchResultDto> ranked = service.rankSchemesForProfile(sampleSchemes(), vikram);

        SchemeMatchResultDto mudra = ranked.get(0);
        assertThat(mudra.getScheme().getId()).isEqualTo("pm-mudra-yojana-03");
        assertThat(mudra.isEligible()).isTrue();
        assertThat(mudra.getMatchScore()).isEqualTo(84);

        SchemeMatchResultDto ladliForVikram = ranked.stream()
                .filter(r -> r.getScheme().getId().equals("mp-ladli-behna-130"))
                .findFirst()
                .orElseThrow();
        assertThat(ladliForVikram.isEligible()).isFalse();
        assertThat(ladliForVikram.getMatchScore()).isEqualTo(29);

        // Central farmer scheme where Vikram fails income ceiling (1,500,000 > 1,000,000) caps raw score (>38) at 38
        UserProfileDto highIncomeFarmer = profile(
                "High Income Farmer", 40, "male", "Punjab", "General",
                "farmer", 1500000, List.of("Agriculture & Crop Subsidies")
        );
        SchemeMatchResultDto capped = service.evaluateSchemeEligibility(sampleSchemes().get(0), highIncomeFarmer);
        assertThat(capped.isEligible()).isFalse();
        assertThat(capped.getMatchScore()).isEqualTo(38);
        assertThat(capped.getCautionNotes()).contains(
                "Annual family income ceiling is ₹10,00,000 (your income: ₹15,00,000)."
        );
    }

    @Test
    void cachesSchemesInMemoryAcrossRepeatedMatchRequests() {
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

        UserProfileDto profile = profile("Ramesh", 42, "male", "Uttar Pradesh", "General", "farmer", 120000, List.of());
        SchemeMatchResponseDto first = service.matchProfile(profile);
        SchemeMatchResponseDto second = service.matchProfile(profile);

        assertThat(first.totalAnalyzed()).isEqualTo(1);
        assertThat(first.matchedCount()).isEqualTo(1);
        assertThat(second.matchedCount()).isEqualTo(1);
        verify(schemeRepository, times(1)).findAll();
    }

    private UserProfileDto profile(
            String name, int age, String gender, String state, String category,
            String occupation, int annualIncome, List<String> interests
    ) {
        UserProfileDto dto = new UserProfileDto();
        dto.setName(name);
        dto.setAge(age);
        dto.setGender(gender);
        dto.setState(state);
        dto.setCategory(category);
        dto.setOccupation(occupation);
        dto.setEducation("undergraduate");
        dto.setAnnualIncome(annualIncome);
        dto.setIsRural(false);
        dto.setHasDisability(false);
        dto.setInterests(interests);
        return dto;
    }

    private List<SchemeDto> sampleSchemes() {
        SchemeDto pmKisan = scheme(
                "pm-kisan-01", "PM-KISAN", "central", null, "Agriculture & Rural",
                18, null, "all", 1000000, List.of("All"), List.of("farmer"), "active"
        );
        SchemeDto postMatric = scheme(
                "post-matric-sc-02", "Post-Matric SC Scholarship", "centrally_sponsored", null, "Education & Learning",
                15, 35, "all", 250000, List.of("SC"), List.of("student"), "active"
        );
        SchemeDto mudra = scheme(
                "pm-mudra-yojana-03", "PMMY Mudra", "central", null, "Business & Entrepreneurship",
                18, 65, "all", null, List.of("All"), List.of("entrepreneur", "artisan", "self_employed", "worker"), "active"
        );
        SchemeDto ladliBehna = scheme(
                "mp-ladli-behna-130", "Mukhyamantri Ladli Behna Yojana", "state", "Madhya Pradesh", "Women and Child",
                21, 60, "female", 250000, List.of("All"), List.of("homemaker", "worker", "farmer", "artisan", "self_employed"), "active"
        );
        return List.of(pmKisan, postMatric, mudra, ladliBehna);
    }

    private SchemeDto scheme(
            String id, String name, String level, String state, String categoryTag,
            Integer ageMin, Integer ageMax, String gender, Integer incomeMax,
            List<String> categories, List<String> occupations, String status
    ) {
        SchemeDto dto = new SchemeDto();
        dto.setId(id);
        dto.setSlug(id);
        dto.setName(name);
        dto.setLevel(level);
        dto.setState(state);
        dto.setCategoryTag(categoryTag);
        dto.setStatus(status);

        SchemeDto.EligibilityDto elig = new SchemeDto.EligibilityDto();
        elig.setAgeMin(ageMin);
        elig.setAgeMax(ageMax);
        elig.setGender(gender);
        elig.setIncomeMax(incomeMax);
        elig.setCategories(categories);
        elig.setOccupations(occupations);
        dto.setEligibility(elig);
        return dto;
    }
}
