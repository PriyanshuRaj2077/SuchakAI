package com.suchakai.backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.suchakai.backend.entity.SchemeEntity;

import java.util.Collections;
import java.util.List;

/**
 * Government scheme DTO matching Scheme interface in lib/types.ts.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SchemeDto {

    private String id;
    private String slug;
    private String name;
    private String nameHindi;
    private String ministry;
    private String level;
    private String state;
    private String categoryTag;
    private String description;
    private String whoIsItFor;
    private EligibilityDto eligibility;
    private List<String> benefits;
    private String benefitAmount;
    private String benefitType;
    private List<String> requiredDocuments;
    private String applicationMode;
    private List<String> applicationProcedure;
    private String officialUrl;
    private String portalName;
    private String deadline;
    private String status;
    private String lastVerifiedDate;
    private List<String> inconsistencies;
    private Boolean isPopular;

    public static SchemeDto fromEntity(SchemeEntity entity) {
        SchemeDto dto = new SchemeDto();
        dto.setId(entity.getId());
        dto.setSlug(entity.getSlug());
        dto.setName(entity.getName());
        dto.setNameHindi(entity.getNameHindi());
        dto.setMinistry(entity.getMinistry());
        dto.setLevel(entity.getLevel());
        dto.setState(entity.getState());
        dto.setCategoryTag(entity.getCategoryTag());
        dto.setDescription(entity.getDescription());
        dto.setWhoIsItFor(entity.getWhoIsItFor());

        EligibilityDto elig = new EligibilityDto();
        elig.setAgeMin(entity.getAgeMin());
        elig.setAgeMax(entity.getAgeMax());
        elig.setGender(entity.getGenderRequirement());
        elig.setIncomeMax(entity.getIncomeMax());
        elig.setCategories(entity.getCategories() != null ? entity.getCategories() : List.of("All"));
        elig.setOccupations(entity.getOccupations() != null ? entity.getOccupations() : Collections.emptyList());
        elig.setEducationMin(entity.getEducationMin());
        elig.setState(entity.getState());
        elig.setResidency(entity.getResidency());
        elig.setRawText(entity.getEligibilityRaw());
        dto.setEligibility(elig);

        dto.setBenefits(entity.getBenefits() != null ? entity.getBenefits() : Collections.emptyList());
        dto.setBenefitAmount(entity.getBenefitAmount());
        dto.setBenefitType(entity.getBenefitType());
        dto.setRequiredDocuments(entity.getRequiredDocuments() != null ? entity.getRequiredDocuments() : Collections.emptyList());
        dto.setApplicationMode(entity.getApplicationMode());
        dto.setApplicationProcedure(entity.getApplicationProcedure() != null ? entity.getApplicationProcedure() : Collections.emptyList());
        dto.setOfficialUrl(entity.getOfficialUrl());
        dto.setPortalName(entity.getPortalName());
        dto.setDeadline(entity.getDeadline());
        dto.setStatus(entity.getStatus());
        dto.setLastVerifiedDate(entity.getLastVerifiedDate() != null ? entity.getLastVerifiedDate().toString() : null);
        dto.setInconsistencies(entity.getInconsistencies() != null && !entity.getInconsistencies().isEmpty()
                ? entity.getInconsistencies()
                : null);
        dto.setIsPopular(entity.getIsPopular());
        return dto;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getNameHindi() { return nameHindi; }
    public void setNameHindi(String nameHindi) { this.nameHindi = nameHindi; }

    public String getMinistry() { return ministry; }
    public void setMinistry(String ministry) { this.ministry = ministry; }

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getCategoryTag() { return categoryTag; }
    public void setCategoryTag(String categoryTag) { this.categoryTag = categoryTag; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getWhoIsItFor() { return whoIsItFor; }
    public void setWhoIsItFor(String whoIsItFor) { this.whoIsItFor = whoIsItFor; }

    public EligibilityDto getEligibility() { return eligibility; }
    public void setEligibility(EligibilityDto eligibility) { this.eligibility = eligibility; }

    public List<String> getBenefits() { return benefits; }
    public void setBenefits(List<String> benefits) { this.benefits = benefits; }

    public String getBenefitAmount() { return benefitAmount; }
    public void setBenefitAmount(String benefitAmount) { this.benefitAmount = benefitAmount; }

    public String getBenefitType() { return benefitType; }
    public void setBenefitType(String benefitType) { this.benefitType = benefitType; }

    public List<String> getRequiredDocuments() { return requiredDocuments; }
    public void setRequiredDocuments(List<String> requiredDocuments) { this.requiredDocuments = requiredDocuments; }

    public String getApplicationMode() { return applicationMode; }
    public void setApplicationMode(String applicationMode) { this.applicationMode = applicationMode; }

    public List<String> getApplicationProcedure() { return applicationProcedure; }
    public void setApplicationProcedure(List<String> applicationProcedure) { this.applicationProcedure = applicationProcedure; }

    public String getOfficialUrl() { return officialUrl; }
    public void setOfficialUrl(String officialUrl) { this.officialUrl = officialUrl; }

    public String getPortalName() { return portalName; }
    public void setPortalName(String portalName) { this.portalName = portalName; }

    public String getDeadline() { return deadline; }
    public void setDeadline(String deadline) { this.deadline = deadline; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getLastVerifiedDate() { return lastVerifiedDate; }
    public void setLastVerifiedDate(String lastVerifiedDate) { this.lastVerifiedDate = lastVerifiedDate; }

    public List<String> getInconsistencies() { return inconsistencies; }
    public void setInconsistencies(List<String> inconsistencies) { this.inconsistencies = inconsistencies; }

    @JsonProperty("isPopular")
    public Boolean getIsPopular() { return isPopular; }
    @JsonProperty("isPopular")
    public void setIsPopular(Boolean isPopular) { this.isPopular = isPopular; }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class EligibilityDto {
        private Integer ageMin;
        private Integer ageMax;
        private String gender;
        private Integer incomeMax;
        private List<String> categories;
        private List<String> occupations;
        private String educationMin;
        private String state;
        private String residency;
        private Boolean isRural;
        private Boolean hasDisability;
        private String rawText;

        public Integer getAgeMin() { return ageMin; }
        public void setAgeMin(Integer ageMin) { this.ageMin = ageMin; }

        public Integer getAgeMax() { return ageMax; }
        public void setAgeMax(Integer ageMax) { this.ageMax = ageMax; }

        public String getGender() { return gender; }
        public void setGender(String gender) { this.gender = gender; }

        public Integer getIncomeMax() { return incomeMax; }
        public void setIncomeMax(Integer incomeMax) { this.incomeMax = incomeMax; }

        public List<String> getCategories() { return categories; }
        public void setCategories(List<String> categories) { this.categories = categories; }

        public List<String> getOccupations() { return occupations; }
        public void setOccupations(List<String> occupations) { this.occupations = occupations; }

        public String getEducationMin() { return educationMin; }
        public void setEducationMin(String educationMin) { this.educationMin = educationMin; }

        public String getState() { return state; }
        public void setState(String state) { this.state = state; }

        public String getResidency() { return residency; }
        public void setResidency(String residency) { this.residency = residency; }

        @JsonProperty("isRural")
        public Boolean getIsRural() { return isRural; }
        @JsonProperty("isRural")
        public void setIsRural(Boolean isRural) { this.isRural = isRural; }

        public Boolean getHasDisability() { return hasDisability; }
        public void setHasDisability(Boolean hasDisability) { this.hasDisability = hasDisability; }

        public String getRawText() { return rawText; }
        public void setRawText(String rawText) { this.rawText = rawText; }
    }
}
