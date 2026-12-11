package com.suchakai.backend.dto;

import java.util.List;

/**
 * Structured AI explanation payload matching AIExplanationResult in lib/gemini.ts.
 */
public record AIExplanationResultDto(
        String summary,
        List<String> matchedPoints,
        List<String> watchouts,
        List<String> nextSteps,
        String source
) {
}
