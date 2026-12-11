package com.suchakai.backend.controller;

import com.suchakai.backend.dto.GeminiExplainRequestDto;
import com.suchakai.backend.dto.SchemeExplainByIdRequestDto;
import com.suchakai.backend.dto.SchemeExplainResponseDto;
import com.suchakai.backend.exception.BadRequestException;
import com.suchakai.backend.service.SchemeExplanationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes /api/schemes/{id}/explain and /api/gemini/explain with contract parity to Next.js routes.
 */
@RestController
public class SchemeExplainController {

    private final SchemeExplanationService schemeExplanationService;

    public SchemeExplainController(SchemeExplanationService schemeExplanationService) {
        this.schemeExplanationService = schemeExplanationService;
    }

    @PostMapping("/api/schemes/{id}/explain")
    public ResponseEntity<SchemeExplainResponseDto> explainByPath(
            @PathVariable("id") String id,
            @RequestBody(required = false) SchemeExplainByIdRequestDto request
    ) {
        if (request == null || request.profile() == null) {
            throw new BadRequestException("User profile is required");
        }
        return ResponseEntity.ok(
                schemeExplanationService.explainScheme(id, request.profile(), "Scheme not found")
        );
    }

    @PostMapping("/api/gemini/explain")
    public ResponseEntity<SchemeExplainResponseDto> explainByBody(
            @RequestBody(required = false) GeminiExplainRequestDto request
    ) {
        if (request == null || request.schemeId() == null || request.schemeId().isBlank() || request.profile() == null) {
            throw new BadRequestException("Scheme ID and citizen profile are required.");
        }
        return ResponseEntity.ok(
                schemeExplanationService.explainScheme(request.schemeId(), request.profile(), "Scheme not found.")
        );
    }
}
