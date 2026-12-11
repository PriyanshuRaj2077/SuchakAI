package com.suchakai.backend.service;

import com.suchakai.backend.dto.SchemeDto;
import com.suchakai.backend.dto.SchemeMatchResponseDto;
import com.suchakai.backend.dto.SchemeMatchResultDto;
import com.suchakai.backend.dto.UserProfileDto;
import com.suchakai.backend.repository.SchemeRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 6-Factor deterministic scheme eligibility & ranking engine ported from lib/matching.ts.
 * Caches public.schemes in memory for 10 minutes to avoid querying Postgres on every request.
 */
@Service
public class SchemeMatchingService {

    private static final Duration CACHE_TTL = Duration.ofMinutes(10);

    private final SchemeRepository schemeRepository;
    private final Object cacheLock = new Object();
    private volatile CachedSchemes cachedSchemes;

    public SchemeMatchingService(SchemeRepository schemeRepository) {
        this.schemeRepository = schemeRepository;
    }

    public SchemeMatchResponseDto matchProfile(UserProfileDto profile) {
        List<SchemeDto> schemes = getCachedSchemes();
        List<SchemeMatchResultDto> ranked = rankSchemesForProfile(schemes, profile);
        int matchedCount = (int) ranked.stream().filter(SchemeMatchResultDto::isEligible).count();
        return new SchemeMatchResponseDto(schemes.size(), matchedCount, ranked);
    }

    public List<SchemeDto> getCachedSchemes() {
        CachedSchemes current = this.cachedSchemes;
        Instant now = Instant.now();
        if (current != null && Duration.between(current.loadedAt(), now).compareTo(CACHE_TTL) < 0) {
            return current.schemes();
        }
        synchronized (cacheLock) {
            current = this.cachedSchemes;
            now = Instant.now();
            if (current != null && Duration.between(current.loadedAt(), now).compareTo(CACHE_TTL) < 0) {
                return current.schemes();
            }
            List<SchemeDto> loaded = schemeRepository.findAll().stream()
                    .map(SchemeDto::fromEntity)
                    .toList();
            this.cachedSchemes = new CachedSchemes(loaded, now);
            return loaded;
        }
    }

    public void clearCache() {
        synchronized (cacheLock) {
            this.cachedSchemes = null;
        }
    }

    public List<SchemeMatchResultDto> rankSchemesForProfile(List<SchemeDto> schemes, UserProfileDto profile) {
        return schemes.stream()
                .map(scheme -> evaluateSchemeEligibility(scheme, profile))
                .sorted(Comparator.comparingInt(SchemeMatchResultDto::getMatchScore).reversed())
                .toList();
    }

    public SchemeMatchResultDto evaluateSchemeEligibility(SchemeDto scheme, UserProfileDto profile) {
        SchemeMatchResultDto.BreakdownDto breakdown = new SchemeMatchResultDto.BreakdownDto();
        List<String> cautionNotes = new ArrayList<>();

        SchemeDto.EligibilityDto eligibility = scheme.getEligibility();
        int profileAge = profile.getAge() != null ? profile.getAge() : 0;
        int profileIncome = profile.getAnnualIncome() != null ? profile.getAnnualIncome() : 0;
        String profileState = profile.getState();
        String profileGender = profile.getGender();
        String profileCategory = profile.getCategory();
        String profileOccupation = profile.getOccupation();
        List<String> profileInterests = profile.getInterests() != null ? profile.getInterests() : Collections.emptyList();

        // 1. State Eligibility
        if ("central".equals(scheme.getLevel())) {
            breakdown.setStateMatched(true);
        } else if (scheme.getState() == null || scheme.getState().isEmpty()
                || "All India".equals(scheme.getState())
                || Objects.equals(scheme.getState(), profileState)) {
            breakdown.setStateMatched(true);
        } else {
            breakdown.setStateMatched(false);
            cautionNotes.add("Scheme is exclusive to residents of " + scheme.getState()
                    + ", but your profile state is " + profileState + ".");
        }

        // 2. Age Check
        int ageMin = eligibility != null && eligibility.getAgeMin() != null ? eligibility.getAgeMin() : 0;
        int ageMax = eligibility != null && eligibility.getAgeMax() != null ? eligibility.getAgeMax() : 120;
        if (profileAge >= ageMin && profileAge <= ageMax) {
            breakdown.setAgeMatched(true);
        } else {
            breakdown.setAgeMatched(false);
            cautionNotes.add("Age limit is " + ageMin + " to " + ageMax
                    + " years (your age: " + profileAge + ").");
        }

        // 3. Gender Check
        String reqGender = eligibility != null && eligibility.getGender() != null ? eligibility.getGender() : "all";
        if ("all".equals(reqGender) || Objects.equals(reqGender, profileGender)) {
            breakdown.setGenderMatched(true);
        } else {
            breakdown.setGenderMatched(false);
            cautionNotes.add("Designated exclusively for " + reqGender + " beneficiaries.");
        }

        // 4. Category Check
        List<String> categories = eligibility != null && eligibility.getCategories() != null
                ? eligibility.getCategories()
                : Collections.emptyList();
        if (categories.contains("All") || (profileCategory != null && categories.contains(profileCategory))) {
            breakdown.setCategoryMatched(true);
        } else {
            breakdown.setCategoryMatched(false);
            cautionNotes.add("Reserved for " + String.join(", ", categories)
                    + " categories (your category: " + profileCategory + ").");
        }

        // 5. Occupation Check
        List<String> occupations = eligibility != null && eligibility.getOccupations() != null
                ? eligibility.getOccupations()
                : Collections.emptyList();
        if (occupations.isEmpty() || (profileOccupation != null && occupations.contains(profileOccupation))) {
            breakdown.setOccupationMatched(true);
        } else {
            breakdown.setOccupationMatched(false);
            String targetOccs = occupations.stream()
                    .map(o -> o.replace("_", " "))
                    .collect(Collectors.joining(", "));
            String userOcc = profileOccupation != null ? profileOccupation.replace("_", " ") : "unspecified";
            cautionNotes.add("Aimed at " + targetOccs + " (your status: " + userOcc + ").");
        }

        // 6. Income Check
        Integer maxIncome = eligibility != null ? eligibility.getIncomeMax() : null;
        if (maxIncome == null || maxIncome == 0 || profileIncome <= maxIncome) {
            breakdown.setIncomeMatched(true);
        } else {
            breakdown.setIncomeMatched(false);
            cautionNotes.add("Annual family income ceiling is ₹" + formatIndianNumber(maxIncome)
                    + " (your income: ₹" + formatIndianNumber(profileIncome) + ").");
        }

        // Calculate Weighted Match Score
        int score = 0;

        // State: 25 pts
        if ("central".equals(scheme.getLevel())) {
            score += 22;
        } else if (Objects.equals(scheme.getState(), profileState)) {
            score += 25;
        }

        // Category: 20 pts
        if (profileCategory != null && categories.contains(profileCategory) && !categories.contains("All")) {
            score += 20;
        } else if (categories.contains("All")) {
            score += 15;
        }

        // Occupation: 20 pts
        if (profileOccupation != null && occupations.contains(profileOccupation)) {
            score += 20;
        } else {
            score += 4;
        }

        // Income: 15 pts
        if (maxIncome == null || maxIncome == 0) {
            score += 12;
        } else if (profileIncome <= maxIncome) {
            double ratio = (double) profileIncome / maxIncome;
            score += (ratio < 0.6) ? 15 : 12;
        }

        // Age & Gender: 10 pts
        if (breakdown.isAgeMatched() && breakdown.isGenderMatched()) {
            score += 10;
        } else if (breakdown.isAgeMatched() || breakdown.isGenderMatched()) {
            score += 5;
        }

        // Bonus for Status & Interest Affinity: 10 pts
        if ("active".equals(scheme.getStatus())) {
            score += 5;
        }
        String lowerCategoryTag = scheme.getCategoryTag() != null
                ? scheme.getCategoryTag().toLowerCase(Locale.ROOT)
                : "";
        boolean interestMatch = profileInterests.stream()
                .filter(Objects::nonNull)
                .anyMatch(interest -> {
                    String lower = interest.toLowerCase(Locale.ROOT);
                    String prefix = lower.substring(0, Math.min(5, lower.length()));
                    return !prefix.isEmpty() && lowerCategoryTag.contains(prefix);
                });
        if (interestMatch) {
            score += 5;
        }

        // Hard gating: If state, age, gender, or income fails, cap score at 38
        boolean isEligible = breakdown.isStateMatched()
                && breakdown.isAgeMatched()
                && breakdown.isGenderMatched()
                && breakdown.isIncomeMatched();
        int finalScore = Math.min(100, Math.max(0, isEligible ? score : Math.min(score, 38)));

        // Plain-language explanation
        String whyItMatches;
        if (isEligible) {
            List<String> reasons = new ArrayList<>();
            if (Objects.equals(scheme.getState(), profileState)) {
                reasons.add("domiciled in " + profileState);
            }
            if (profileCategory != null && categories.contains(profileCategory)) {
                reasons.add("belonging to " + profileCategory + " category");
            }
            if (profileOccupation != null && occupations.contains(profileOccupation)) {
                reasons.add("current role as " + profileOccupation.replace("_", " "));
            }
            if (maxIncome != null && maxIncome > 0 && profileIncome <= maxIncome) {
                reasons.add("annual income within ₹"
                        + String.format(Locale.US, "%.1f", maxIncome / 100000.0) + "L ceiling");
            }

            if (!reasons.isEmpty()) {
                whyItMatches = "Strongly recommended based on your " + String.join(", ", reasons) + ".";
            } else {
                String levelLabel = scheme.getLevel() != null ? scheme.getLevel().replace("_", " ") : "scheme";
                whyItMatches = "Matches your broad demographic and occupation profile under "
                        + levelLabel + " guidelines.";
            }
        } else {
            whyItMatches = !cautionNotes.isEmpty()
                    ? "May not be directly accessible: " + cautionNotes.get(0)
                    : "Does not strictly align with your current demographic eligibility requirements.";
        }

        SchemeMatchResultDto result = new SchemeMatchResultDto();
        result.setScheme(scheme);
        result.setMatchScore(finalScore);
        result.setEligible(isEligible);
        result.setWhyItMatches(whyItMatches);
        result.setBreakdown(breakdown);
        result.setCautionNotes(cautionNotes.isEmpty() ? null : cautionNotes);
        return result;
    }

    private String formatIndianNumber(int value) {
        if (value < 0) {
            return "-" + formatIndianNumber(-value);
        }
        String digits = Integer.toString(value);
        int len = digits.length();
        if (len <= 3) {
            return digits;
        }
        StringBuilder sb = new StringBuilder();
        int firstGroup = len - 3;
        for (int i = 0; i < firstGroup; i++) {
            sb.append(digits.charAt(i));
            int remaining = firstGroup - 1 - i;
            if (remaining > 0 && remaining % 2 == 0) {
                sb.append(',');
            }
        }
        sb.append(',').append(digits, firstGroup, len);
        return sb.toString();
    }

    private record CachedSchemes(List<SchemeDto> schemes, Instant loadedAt) {
    }
}
