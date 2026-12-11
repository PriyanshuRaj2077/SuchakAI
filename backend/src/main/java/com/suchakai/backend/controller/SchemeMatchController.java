package com.suchakai.backend.controller;

import com.suchakai.backend.dto.SchemeMatchResponseDto;
import com.suchakai.backend.dto.UserProfileDto;
import com.suchakai.backend.service.SchemeMatchingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Deterministic scheme matching endpoint mirroring POST /api/schemes/match.
 */
@RestController
public class SchemeMatchController {

    private final SchemeMatchingService schemeMatchingService;

    public SchemeMatchController(SchemeMatchingService schemeMatchingService) {
        this.schemeMatchingService = schemeMatchingService;
    }

    @PostMapping("/api/schemes/match")
    public ResponseEntity<SchemeMatchResponseDto> matchSchemes(@Valid @RequestBody UserProfileDto profile) {
        return ResponseEntity.ok(schemeMatchingService.matchProfile(profile));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<Map<String, String>> handleInvalidProfile() {
        return ResponseEntity.badRequest().body(Map.of("error", "Valid user profile is required"));
    }
}
