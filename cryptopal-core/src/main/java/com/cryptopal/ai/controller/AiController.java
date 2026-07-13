package com.cryptopal.ai.controller;

import com.cryptopal.ai.dto.ChatRequest;
import com.cryptopal.ai.dto.ChatResponse;
import com.cryptopal.ai.service.AiInsightsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST gateway for the AI Insights module. Protected by the auth interceptor,
 * which resolves the session token into the "userId" request attribute used
 * to scope the AI context to the calling user only.
 */
@RestController
@RequestMapping("/api/ai")
@Tag(name = "AI Insights", description = "Gemini-powered chat about the user's account and the market")
@RequiredArgsConstructor
public class AiController {

    private final AiInsightsService aiInsightsService;

    @PostMapping("/chat")
    @Operation(summary = "Chat with the AI assistant",
            description = "Answers questions about account info, portfolio, recent transactions, and market trends. "
                    + "Returns success=false with a friendly message if the LLM is unavailable.")
    public ResponseEntity<ChatResponse> chat(@RequestAttribute("userId") Long userId,
                                             @Valid @RequestBody ChatRequest request) {
        return ResponseEntity.ok(aiInsightsService.chat(userId, request.getMessage()));
    }
}
