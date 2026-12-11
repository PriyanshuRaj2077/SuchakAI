package com.suchakai.backend.dto;

import java.util.List;

public record ChatResponseDto(
        String response,
        String source,
        List<ChatSchemeSummaryDto> schemes
) {
    public record ChatSchemeSummaryDto(String name, int matchScore) {
    }
}
