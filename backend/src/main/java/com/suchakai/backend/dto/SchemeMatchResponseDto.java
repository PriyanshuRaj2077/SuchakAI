package com.suchakai.backend.dto;

import java.util.List;

/**
 * Response contract matching POST /api/schemes/match in app/api/schemes/match/route.ts.
 */
public record SchemeMatchResponseDto(
        int totalAnalyzed,
        int matchedCount,
        List<SchemeMatchResultDto> results
) {
}
