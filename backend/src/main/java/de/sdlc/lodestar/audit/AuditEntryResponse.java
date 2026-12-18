package de.sdlc.lodestar.audit;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

public record AuditEntryResponse(
        UUID id,
        @JsonProperty("object_ref") String objectRef,
        String action,
        String actor,
        @JsonProperty("occurred_at") Instant occurredAt,
        String details,
        @JsonProperty("prev_hash") String previousHash,
        String hash) {}
