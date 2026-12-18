package de.sdlc.lodestar.handoff;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
public class OutboxWriter {

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private final String sourceSystem;
    private final String sourceInstance;

    public OutboxWriter(JdbcTemplate jdbc, ObjectMapper objectMapper,
                        @Value("${spring.application.name:lodestar}") String sourceSystem,
                        @Value("${lodestar.handoff.source-instance:local}") String sourceInstance) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
        this.sourceSystem = sourceSystem;
        this.sourceInstance = sourceInstance;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public UUID enqueue(UUID ideaId, String eventType, Map<String, ?> payload) {
        try {
            Instant now = Instant.now();
            UUID eventId = UUID.randomUUID();
            String traceId = UUID.randomUUID().toString().replace("-", "");
            jdbc.update("""
                    INSERT INTO event_outbox
                        (event_id, idea_id, event_type, payload, trace_id, occurred_at,
                         source_system, source_instance, available_at, created_at, updated_at)
                    VALUES (?, ?, ?, ?::jsonb, ?, ?, ?, ?, ?, ?, ?)
                    """, eventId, ideaId, eventType, objectMapper.writeValueAsString(payload), traceId,
                    Timestamp.from(now), sourceSystem, sourceInstance,
                    Timestamp.from(now), Timestamp.from(now), Timestamp.from(now));
            return eventId;
        } catch (JacksonException exception) {
            throw new IllegalStateException("Could not serialize outbox payload", exception);
        }
    }
}
