package com.suchakai.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * JPA entity mapped to Supabase public.schemes table.
 */
@Entity
@Table(name = "schemes", schema = "public")
public class SchemeEntity {

    @Id
    @Column(name = "id", nullable = false)
    private String id;

    @Column(name = "slug", nullable = false, unique = true)
    private String slug;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "name_hindi")
    private String nameHindi;

    @Column(name = "ministry", nullable = false)
    private String ministry;

    @Column(name = "level", nullable = false)
    private String level;

    @Column(name = "state")
    private String state;

    @Column(name = "category_tag", nullable = false)
    private String categoryTag;

    @Column(name = "description", nullable = false, columnDefinition = "text")
    private String description;

    @Column(name = "who_is_it_for", nullable = false, columnDefinition = "text")
    private String whoIsItFor;

    @Column(name = "age_min")
    private Integer ageMin;

    @Column(name = "age_max")
    private Integer ageMax;

    @Column(name = "gender_requirement")
    private String genderRequirement;

    @Column(name = "income_max")
    private Integer incomeMax;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "categories", columnDefinition = "text[]")
    private List<String> categories;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "occupations", columnDefinition = "text[]")
    private List<String> occupations;

    @Column(name = "education_min")
    private String educationMin;

    @Column(name = "residency")
    private String residency;

    @Column(name = "eligibility_raw", nullable = false, columnDefinition = "text")
    private String eligibilityRaw;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "benefits", nullable = false, columnDefinition = "text[]")
    private List<String> benefits;

    @Column(name = "benefit_amount")
    private String benefitAmount;

    @Column(name = "benefit_type", nullable = false)
    private String benefitType;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "required_documents", nullable = false, columnDefinition = "text[]")
    private List<String> requiredDocuments;

    @Column(name = "application_mode", nullable = false)
    private String applicationMode;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "application_procedure", nullable = false, columnDefinition = "text[]")
    private List<String> applicationProcedure;

    @Column(name = "official_url", nullable = false)
    private String officialUrl;

    @Column(name = "portal_name", nullable = false)
    private String portalName;

    @Column(name = "deadline")
    private String deadline;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "last_verified_date", nullable = false)
    private LocalDate lastVerifiedDate;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "inconsistencies", columnDefinition = "text[]")
    private List<String> inconsistencies;

    @Column(name = "is_popular")
    private Boolean isPopular;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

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

    public Integer getAgeMin() { return ageMin; }
    public void setAgeMin(Integer ageMin) { this.ageMin = ageMin; }

    public Integer getAgeMax() { return ageMax; }
    public void setAgeMax(Integer ageMax) { this.ageMax = ageMax; }

    public String getGenderRequirement() { return genderRequirement; }
    public void setGenderRequirement(String genderRequirement) { this.genderRequirement = genderRequirement; }

    public Integer getIncomeMax() { return incomeMax; }
    public void setIncomeMax(Integer incomeMax) { this.incomeMax = incomeMax; }

    public List<String> getCategories() { return categories; }
    public void setCategories(List<String> categories) { this.categories = categories; }

    public List<String> getOccupations() { return occupations; }
    public void setOccupations(List<String> occupations) { this.occupations = occupations; }

    public String getEducationMin() { return educationMin; }
    public void setEducationMin(String educationMin) { this.educationMin = educationMin; }

    public String getResidency() { return residency; }
    public void setResidency(String residency) { this.residency = residency; }

    public String getEligibilityRaw() { return eligibilityRaw; }
    public void setEligibilityRaw(String eligibilityRaw) { this.eligibilityRaw = eligibilityRaw; }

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

    public LocalDate getLastVerifiedDate() { return lastVerifiedDate; }
    public void setLastVerifiedDate(LocalDate lastVerifiedDate) { this.lastVerifiedDate = lastVerifiedDate; }

    public List<String> getInconsistencies() { return inconsistencies; }
    public void setInconsistencies(List<String> inconsistencies) { this.inconsistencies = inconsistencies; }

    public Boolean getIsPopular() { return isPopular; }
    public void setIsPopular(Boolean isPopular) { this.isPopular = isPopular; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
