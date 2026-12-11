package com.suchakai.backend.dto;

public record SchemeExplainResponseDto(
        String schemeId,
        String schemeName,
        AIExplanationResultDto explanation
) {
}
