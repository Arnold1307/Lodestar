package de.sdlc.lodestar.handoff;

import java.time.Instant;
import java.util.UUID;

public record OutboxEvent(
        UUID eventId,
        UUID ideaId,
        String eventType,
        String payload,
        Instant occurredAt,
        String traceId,
        String sourceSystem,
        String sourceInstance,
        int attemptCount) {}
