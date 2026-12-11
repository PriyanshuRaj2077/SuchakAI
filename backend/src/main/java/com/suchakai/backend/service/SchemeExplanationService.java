package com.suchakai.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.suchakai.backend.client.GeminiClient;
import com.suchakai.backend.dto.AIExplanationResultDto;
import com.suchakai.backend.dto.SchemeDto;
import com.suchakai.backend.dto.SchemeExplainResponseDto;
import com.suchakai.backend.dto.UserProfileDto;
import com.suchakai.backend.entity.ExplanationCacheEntity;
import com.suchakai.backend.entity.SchemeEntity;
import com.suchakai.backend.exception.ResourceNotFoundException;
import com.suchakai.backend.repository.ExplanationCacheRepository;
import com.suchakai.backend.repository.SchemeRepository;
import com.suchakai.backend.util.NumberFormatUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Generates personalized AI scheme explanations using Gemini + 24h DB cache in public.explanation_cache,
 * with a deterministic rule-based fallback matching lib/gemini.ts.
 */
@Service
public class SchemeExplanationService {

    private static final Logger log = LoggerFactory.getLogger(SchemeExplanationService.class);
    private static final Duration CACHE_TTL = Duration.ofHours(24);

    private final SchemeRepository schemeRepository;
    private final ExplanationCacheRepository explanationCacheRepository;
    private final SchemeMatchingService schemeMatchingService;
    private final GeminiClient geminiClient;
    private final ObjectMapper objectMapper;

    public SchemeExplanationService(
            SchemeRepository schemeRepository,
            ExplanationCacheRepository explanationCacheRepository,
            SchemeMatchingService schemeMatchingService,
            GeminiClient geminiClient,
            ObjectMapper objectMapper
    ) {
        this.schemeRepository = schemeRepository;
        this.explanationCacheRepository = explanationCacheRepository;
        this.schemeMatchingService = schemeMatchingService;
        this.geminiClient = geminiClient;
        this.objectMapper = objectMapper;
    }

    public SchemeExplainResponseDto explainScheme(String idOrSlug, UserProfileDto profile, String notFoundMessage) {
        SchemeEntity entity = schemeRepository.findByIdOrSlug(idOrSlug, idOrSlug)
                .orElseThrow(() -> new ResourceNotFoundException(notFoundMessage));
        SchemeDto scheme = SchemeDto.fromEntity(entity);
        AIExplanationResultDto explanation = getGeminiSchemeExplanation(scheme, profile);
        return new SchemeExplainResponseDto(scheme.getId(), scheme.getName(), explanation);
    }

    public AIExplanationResultDto getGeminiSchemeExplanation(SchemeDto scheme, UserProfileDto profile) {
        String cacheKey = buildCacheKey(scheme.getId(), profile);

        // 1. Check public.explanation_cache (24h TTL)
        Optional<ExplanationCacheEntity> cachedOpt = explanationCacheRepository.findByCacheKey(cacheKey);
        if (cachedOpt.isPresent()) {
            ExplanationCacheEntity cached = cachedOpt.get();
            if (isFresh(cached.getCreatedAt())) {
                try {
                    return objectMapper.readValue(cached.getExplanation(), AIExplanationResultDto.class);
                } catch (Exception ex) {
                    log.warn("Failed to parse cached explanation for key {}: {}", cacheKey, ex.getMessage());
                }
            }
        }

        // 2. Call Gemini API if configured
        if (geminiClient.isConfigured()) {
            try {
                String prompt = buildPrompt(scheme, profile);
                String rawJson = geminiClient.generateJsonContent(prompt);
                AIExplanationResultDto result = parseGeminiResponse(rawJson);

                saveToCache(cacheKey, scheme, profile, result, cachedOpt.orElse(null));
                return result;
            } catch (Exception ex) {
                log.warn("Gemini API call failed, falling back to deterministic explanation generator: {}", ex.getMessage());
            }
        }

        // 3. Deterministic rule fallback
        return buildRuleFallback(scheme, profile);
    }

    String buildCacheKey(String schemeId, UserProfileDto profile) {
        int income = profile.getAnnualIncome() != null ? profile.getAnnualIncome() : 0;
        int bucket = Math.floorDiv(income, 50000);
        return schemeId + "_" + safe(profile.getCategory()) + "_" + safe(profile.getState())
                + "_" + safe(profile.getOccupation()) + "_" + bucket;
    }

    private boolean isFresh(OffsetDateTime createdAt) {
        return createdAt != null && Duration.between(createdAt, OffsetDateTime.now()).compareTo(CACHE_TTL) < 0;
    }

    private void saveToCache(
            String cacheKey,
            SchemeDto scheme,
            UserProfileDto profile,
            AIExplanationResultDto result,
            ExplanationCacheEntity existing
    ) {
        try {
            ExplanationCacheEntity entity = existing != null ? existing : new ExplanationCacheEntity();
            entity.setCacheKey(cacheKey);
            entity.setSchemeId(scheme.getId());
            entity.setExplanation(objectMapper.writeValueAsString(result));
            entity.setMatchScore(schemeMatchingService.evaluateSchemeEligibility(scheme, profile).getMatchScore());
            entity.setCreatedAt(OffsetDateTime.now());
            explanationCacheRepository.save(entity);
        } catch (Exception ex) {
            log.warn("Failed to save explanation cache for key {}: {}", cacheKey, ex.getMessage());
        }
    }

    private AIExplanationResultDto parseGeminiResponse(String rawJson) throws Exception {
        JsonNode node = objectMapper.readTree(rawJson);
        String summary = textOrDefault(node.get("summary"),
                "Eligible based on your declared demographic and income profile.");
        List<String> matchedPoints = stringListOrDefault(node.get("matchedPoints"),
                List.of("Criteria matched with official parameters"));
        List<String> watchouts = stringListOrDefault(node.get("watchouts"),
                List.of("Ensure your Aadhaar is linked to your active bank account"));
        List<String> nextSteps = stringListOrDefault(node.get("nextSteps"),
                List.of("Verify required documents and submit on the official portal"));
        return new AIExplanationResultDto(summary, matchedPoints, watchouts, nextSteps, "gemini");
    }

    private String textOrDefault(JsonNode node, String fallback) {
        if (node == null || node.isNull() || node.asText().isBlank()) {
            return fallback;
        }
        return node.asText();
    }

    private List<String> stringListOrDefault(JsonNode node, List<String> fallback) {
        if (node == null || !node.isArray() || node.isEmpty()) {
            return fallback;
        }
        List<String> items = new ArrayList<>();
        for (JsonNode element : node) {
            if (element != null && !element.isNull() && !element.asText().isBlank()) {
                items.add(element.asText());
            }
        }
        return items.isEmpty() ? fallback : items;
    }

    private String buildPrompt(SchemeDto scheme, UserProfileDto profile) {
        String stateLabel = scheme.getState() != null && !scheme.getState().isBlank() ? scheme.getState() : "All India";
        String eligibilityRaw = scheme.getEligibility() != null ? safe(scheme.getEligibility().getRawText()) : "";
        String benefits = scheme.getBenefits() != null ? String.join("; ", scheme.getBenefits()) : "";
        String docs = scheme.getRequiredDocuments() != null ? String.join(", ", scheme.getRequiredDocuments()) : "";
        int annualIncome = profile.getAnnualIncome() != null ? profile.getAnnualIncome() : 0;

        return """
                You are SuchakAI's Government Scheme Advisor for Indian citizens.
                Analyze this scheme against the citizen's profile and explain in clear, reassuring, and precise language why they qualify and what immediate steps they should take.

                Scheme:
                Name: %s
                Ministry: %s
                Level: %s (State: %s)
                Target Beneficiaries: %s
                Eligibility Rules: %s
                Benefits: %s
                Required Documents: %s

                Citizen Profile:
                Age: %s years
                Gender: %s
                State of Residence: %s
                Category/Caste: %s
                Occupation: %s
                Education: %s
                Annual Family Income: ₹%s

                Output ONLY a JSON object with this exact structure:
                {
                  "summary": "2-3 sentences explaining exactly why this scheme matches their personal background.",
                  "matchedPoints": [
                    "Checkmark point 1 highlighting met criteria (e.g. domiciled in state)",
                    "Checkmark point 2 highlighting income/caste eligibility"
                  ],
                  "watchouts": [
                    "Caveat or prerequisite they must check (e.g. certificate validity, Aadhaar bank linking)"
                  ],
                  "nextSteps": [
                    "Concrete step 1 (e.g. keep land records / marksheet ready)",
                    "Concrete step 2 (visit official portal link)"
                  ]
                }""".formatted(
                safe(scheme.getName()),
                safe(scheme.getMinistry()),
                safe(scheme.getLevel()),
                stateLabel,
                safe(scheme.getWhoIsItFor()),
                eligibilityRaw,
                benefits,
                docs,
                profile.getAge() != null ? profile.getAge() : 0,
                safe(profile.getGender()),
                safe(profile.getState()),
                safe(profile.getCategory()),
                safe(profile.getOccupation()),
                safe(profile.getEducation()),
                NumberFormatUtils.formatIndianNumber(annualIncome)
        );
    }

    private AIExplanationResultDto buildRuleFallback(SchemeDto scheme, UserProfileDto profile) {
        List<String> matchedPoints = new ArrayList<>();
        String profileState = safe(profile.getState());
        String profileCategory = safe(profile.getCategory());
        String profileOccupation = safe(profile.getOccupation());
        int annualIncome = profile.getAnnualIncome() != null ? profile.getAnnualIncome() : 0;

        if ("central".equals(scheme.getLevel())) {
            matchedPoints.add("Pan-India Central Scheme: Available to citizens living in " + profileState + ".");
        } else if (Objects.equals(scheme.getState(), profileState)) {
            matchedPoints.add("State Specific: Domiciled in " + profileState + ", matching this state government welfare initiative.");
        }

        SchemeDto.EligibilityDto eligibility = scheme.getEligibility();
        List<String> categories = eligibility != null && eligibility.getCategories() != null
                ? eligibility.getCategories()
                : Collections.emptyList();
        if (categories.contains(profileCategory)) {
            matchedPoints.add("Category Match: Specifically reserved for " + profileCategory + " beneficiaries.");
        } else if (categories.contains("All")) {
            matchedPoints.add("Open to all categories including " + profileCategory + ".");
        }

        List<String> occupations = eligibility != null && eligibility.getOccupations() != null
                ? eligibility.getOccupations()
                : Collections.emptyList();
        if (occupations.contains(profileOccupation)) {
            matchedPoints.add("Occupation Aligned: Targets individuals working as " + profileOccupation.replace("_", " ") + ".");
        }

        Integer incomeMax = eligibility != null ? eligibility.getIncomeMax() : null;
        if (incomeMax != null && incomeMax > 0) {
            matchedPoints.add("Income Verified: Your ₹"
                    + String.format(Locale.US, "%.1f", annualIncome / 100000.0)
                    + "L annual income is comfortably below the ₹"
                    + String.format(Locale.US, "%.1f", incomeMax / 100000.0) + "L ceiling.");
        }

        if (matchedPoints.isEmpty()) {
            matchedPoints.add("Matches standard demographic guidelines");
        }

        List<String> watchouts = new ArrayList<>();
        watchouts.add("Aadhaar Direct Benefit Transfer (DBT): Bank account must be actively seeded with NPCI/Aadhaar.");
        watchouts.add("Certificates Validity: Ensure your caste/income certificates are issued for the current fiscal cycle.");
        if (scheme.getInconsistencies() != null && !scheme.getInconsistencies().isEmpty()) {
            watchouts.add("Portal Notice: " + scheme.getInconsistencies().get(0));
        }

        List<String> docs = scheme.getRequiredDocuments() != null
                ? scheme.getRequiredDocuments().stream().limit(2).toList()
                : Collections.emptyList();
        List<String> nextSteps = List.of(
                "Gather documents: " + String.join(" and ", docs) + ".",
                "Visit official portal (" + safe(scheme.getPortalName()) + ") and apply via " + safe(scheme.getApplicationMode()) + " channel."
        );

        String summary = "SuchakAI matched this " + safe(scheme.getCategoryTag())
                + " initiative to your profile because your status as a "
                + profileOccupation.replace("_", " ") + " in " + profileState
                + " satisfies the central guidelines.";

        return new AIExplanationResultDto(summary, matchedPoints, watchouts, nextSteps, "rule_fallback");
    }

    private String safe(String val) {
        return val != null ? val : "";
    }
}
