package com.suchakai.backend.dto;

public record ChatRequestDto(
        String message,
        UserProfileDto profile,
        String conversationId
) {
}
