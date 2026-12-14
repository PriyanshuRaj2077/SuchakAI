package com.suchakai.backend.service;

import com.suchakai.backend.dto.SchemeDto;
import com.suchakai.backend.exception.ResourceNotFoundException;
import com.suchakai.backend.repository.SchemeRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/**
 * Serves the government schemes catalog and detail views backed by public.schemes
 * and the 10-minute in-memory cache in SchemeMatchingService.
 */
@Service
public class SchemeCatalogService {

    private final SchemeMatchingService schemeMatchingService;
    private final SchemeRepository schemeRepository;

    public SchemeCatalogService(
            SchemeMatchingService schemeMatchingService,
            SchemeRepository schemeRepository
    ) {
        this.schemeMatchingService = schemeMatchingService;
        this.schemeRepository = schemeRepository;
    }

    public List<SchemeDto> listActiveSchemes(
            String query,
            String category,
            String state,
            String level,
            Boolean popular
    ) {
        String normalizedQuery = normalize(query);
        String normalizedCategory = normalizeFilter(category);
        String normalizedState = normalizeFilter(state);
        String normalizedLevel = normalizeFilter(level);

        return schemeMatchingService.getCachedSchemes().stream()
                .filter(s -> s.getStatus() == null || "active".equalsIgnoreCase(s.getStatus()))
                .filter(s -> matchesQuery(s, normalizedQuery))
                .filter(s -> normalizedCategory == null
                        || (s.getCategoryTag() != null && s.getCategoryTag().equalsIgnoreCase(normalizedCategory)))
                .filter(s -> normalizedState == null
                        || (s.getState() != null && s.getState().equalsIgnoreCase(normalizedState)))
                .filter(s -> normalizedLevel == null
                        || (s.getLevel() != null && s.getLevel().equalsIgnoreCase(normalizedLevel)))
                .filter(s -> popular == null || Boolean.TRUE.equals(s.getIsPopular()) == popular)
                .toList();
    }

    public SchemeDto getSchemeByIdOrSlug(String idOrSlug) {
        return schemeMatchingService.findInWarmCache(idOrSlug)
                .or(() -> schemeRepository.findByIdOrSlug(idOrSlug, idOrSlug).map(SchemeDto::fromEntity))
                .orElseThrow(() -> new ResourceNotFoundException("Scheme not found"));
    }

    private boolean matchesQuery(SchemeDto scheme, String query) {
        if (query == null) {
            return true;
        }
        return containsIgnoreCase(scheme.getName(), query)
                || containsIgnoreCase(scheme.getNameHindi(), query)
                || containsIgnoreCase(scheme.getDescription(), query)
                || containsIgnoreCase(scheme.getMinistry(), query);
    }

    private boolean containsIgnoreCase(String value, String lowerQuery) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(lowerQuery);
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim().toLowerCase(Locale.ROOT);
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizeFilter(String value) {
        String trimmed = normalize(value);
        return (trimmed == null || "all".equals(trimmed)) ? null : trimmed;
    }
}
