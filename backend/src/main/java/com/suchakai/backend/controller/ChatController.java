package com.suchakai.backend.controller;

import com.suchakai.backend.dto.ChatRequestDto;
import com.suchakai.backend.dto.ChatResponseDto;
import com.suchakai.backend.service.ChatService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes POST /api/chat with contract parity to app/api/chat/route.ts.
 */
@RestController
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/api/chat")
    public ResponseEntity<ChatResponseDto> chat(@RequestBody(required = false) ChatRequestDto request) {
        return ResponseEntity.ok(chatService.chat(request));
    }
}
