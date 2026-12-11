package com.suchakai.backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Eligibility evaluation result matching SchemeMatchResult in lib/types.ts.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SchemeMatchResultDto {

    private SchemeDto scheme;
    private int matchScore;
    private boolean isEligible;
    private String whyItMatches;
    private BreakdownDto breakdown;
    private List<String> cautionNotes;

    public SchemeDto getScheme() { return scheme; }
    public void setScheme(SchemeDto scheme) { this.scheme = scheme; }

    public int getMatchScore() { return matchScore; }
    public void setMatchScore(int matchScore) { this.matchScore = matchScore; }

    @JsonProperty("isEligible")
    public boolean isEligible() { return isEligible; }
    @JsonProperty("isEligible")
    public void setEligible(boolean eligible) { isEligible = eligible; }

    public String getWhyItMatches() { return whyItMatches; }
    public void setWhyItMatches(String whyItMatches) { this.whyItMatches = whyItMatches; }

    public BreakdownDto getBreakdown() { return breakdown; }
    public void setBreakdown(BreakdownDto breakdown) { this.breakdown = breakdown; }

    public List<String> getCautionNotes() { return cautionNotes; }
    public void setCautionNotes(List<String> cautionNotes) { this.cautionNotes = cautionNotes; }

    public static class BreakdownDto {
        private boolean stateMatched;
        private boolean ageMatched;
        private boolean genderMatched;
        private boolean categoryMatched;
        private boolean occupationMatched;
        private boolean incomeMatched;

        public boolean isStateMatched() { return stateMatched; }
        public void setStateMatched(boolean stateMatched) { this.stateMatched = stateMatched; }

        public boolean isAgeMatched() { return ageMatched; }
        public void setAgeMatched(boolean ageMatched) { this.ageMatched = ageMatched; }

        public boolean isGenderMatched() { return genderMatched; }
        public void setGenderMatched(boolean genderMatched) { this.genderMatched = genderMatched; }

        public boolean isCategoryMatched() { return categoryMatched; }
        public void setCategoryMatched(boolean categoryMatched) { this.categoryMatched = categoryMatched; }

        public boolean isOccupationMatched() { return occupationMatched; }
        public void setOccupationMatched(boolean occupationMatched) { this.occupationMatched = occupationMatched; }

        public boolean isIncomeMatched() { return incomeMatched; }
        public void setIncomeMatched(boolean incomeMatched) { this.incomeMatched = incomeMatched; }
    }
}
