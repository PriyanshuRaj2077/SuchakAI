package com.suchakai.backend.controller;

import com.suchakai.backend.dto.SchemeDto;
import com.suchakai.backend.service.SchemeCatalogService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Exposes public scheme listing, filtering, and detail endpoints backed by public.schemes.
 */
@RestController
public class SchemeController {

    private final SchemeCatalogService schemeCatalogService;

    public SchemeController(SchemeCatalogService schemeCatalogService) {
        this.schemeCatalogService = schemeCatalogService;
    }

    @GetMapping("/api/schemes")
    public ResponseEntity<List<SchemeDto>> listSchemes(
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "state", required = false) String state,
            @RequestParam(name = "level", required = false) String level,
            @RequestParam(name = "popular", required = false) Boolean popular
    ) {
        return ResponseEntity.ok(
                schemeCatalogService.listActiveSchemes(q, category, state, level, popular)
        );
    }

    @GetMapping("/api/schemes/{id}")
    public ResponseEntity<SchemeDto> getScheme(@PathVariable("id") String id) {
        return ResponseEntity.ok(schemeCatalogService.getSchemeByIdOrSlug(id));
    }
}
