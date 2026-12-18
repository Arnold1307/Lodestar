package de.sdlc.lodestar.handoff;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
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

    public OutboxWriter(JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(String eventType, Map<String, ?> payload) {
        try {
            Instant now = Instant.now();
            jdbc.update("""
                    INSERT INTO event_outbox (event_id, event_type, payload, available_at, created_at)
                    VALUES (?, ?, ?::jsonb, ?, ?)
                    """, UUID.randomUUID(), eventType, objectMapper.writeValueAsString(payload),
                    Timestamp.from(now), Timestamp.from(now));
        } catch (JacksonException exception) {
            throw new IllegalStateException("Could not serialize outbox payload", exception);
        }
    }
}
