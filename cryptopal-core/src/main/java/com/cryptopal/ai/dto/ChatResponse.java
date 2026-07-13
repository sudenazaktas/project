package com.cryptopal.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Answer returned to the chat interface. When the LLM is unreachable the
 * backend still responds with this same structure (success=false and a
 * human-readable reply) instead of surfacing a raw server error — this is
 * the "resilient error fallback" required by the spec.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {

    /** Markdown-formatted answer, or a friendly fallback message on failure. */
    private String reply;

    /** False when the reply is a fallback produced because the LLM call failed. */
    private boolean success;

    private LocalDateTime timestamp;
}
