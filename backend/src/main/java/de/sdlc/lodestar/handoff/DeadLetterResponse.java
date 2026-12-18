package de.sdlc.lodestar.handoff;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

public record DeadLetterResponse(
        @JsonProperty("event_id") UUID eventId,
        @JsonProperty("event_type") String eventType,
        @JsonProperty("idea_ref") String ideaRef,
        @JsonProperty("attempt_count") int attemptCount,
        @JsonProperty("last_error") String lastError,
        @JsonProperty("receiver_receipt") String receiverReceipt,
        @JsonProperty("created_at") Instant createdAt) {}
