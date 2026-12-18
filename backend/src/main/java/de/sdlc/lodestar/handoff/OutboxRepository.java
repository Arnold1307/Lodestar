package de.sdlc.lodestar.handoff;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public class OutboxRepository {

    private static final int BATCH_SIZE = 25;
    private final JdbcTemplate jdbc;

    public OutboxRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public List<OutboxEvent> claimDue() {
        return jdbc.query("""
                WITH picked AS (
                    SELECT event_id
                    FROM event_outbox
                    WHERE (status = 'PENDING' AND available_at <= now())
                       OR (status = 'SENDING' AND lease_until <= now())
                    ORDER BY created_at
                    LIMIT ?
                    FOR UPDATE SKIP LOCKED
                )
                UPDATE event_outbox AS outbox
                SET status = 'SENDING',
                    attempt_count = outbox.attempt_count + 1,
                    lease_until = now() + interval '2 minutes',
                    updated_at = now()
                FROM picked
                WHERE outbox.event_id = picked.event_id
                RETURNING outbox.event_id, outbox.idea_id, outbox.event_type, outbox.payload::text,
                          outbox.occurred_at, outbox.trace_id, outbox.source_system,
                          outbox.source_instance, outbox.attempt_count
                """, (row, index) -> new OutboxEvent(
                row.getObject("event_id", UUID.class),
                row.getObject("idea_id", UUID.class),
                row.getString("event_type"),
                row.getString("payload"),
                row.getTimestamp("occurred_at").toInstant(),
                row.getString("trace_id").trim(),
                row.getString("source_system"),
                row.getString("source_instance"),
                row.getInt("attempt_count")), BATCH_SIZE);
    }

    @Transactional(readOnly = true)
    public List<DeadLetterResponse> findDeadLetters() {
        return jdbc.query("""
                SELECT outbox.event_id, outbox.event_type, idea.idea_ref, outbox.attempt_count,
                       outbox.last_error, outbox.receiver_receipt::text, outbox.created_at
                FROM event_outbox AS outbox
                LEFT JOIN idea ON idea.id = outbox.idea_id
                WHERE outbox.status = 'DEAD_LETTER'
                ORDER BY outbox.updated_at DESC
                LIMIT 100
                """, (row, index) -> new DeadLetterResponse(
                row.getObject("event_id", UUID.class),
                row.getString("event_type"),
                row.getString("idea_ref"),
                row.getInt("attempt_count"),
                row.getString("last_error"),
                row.getString("receiver_receipt"),
                row.getTimestamp("created_at").toInstant()));
    }

    @Transactional
    public boolean markDelivered(OutboxEvent event, String receiptJson) {
        int updated = jdbc.update("""
                UPDATE event_outbox
                SET status = 'DELIVERED', receiver_receipt = ?::jsonb, lease_until = NULL,
                    last_error = NULL, updated_at = now()
                WHERE event_id = ? AND status = 'SENDING' AND attempt_count = ?
                """, receiptJson, event.eventId(), event.attemptCount());
        if (updated == 1 && "idea.accepted".equals(event.eventType()) && event.ideaId() != null) {
            jdbc.update("UPDATE idea SET handoff_status = 'DELIVERED' WHERE id = ?",
                    event.ideaId());
        }
        return updated == 1;
    }

    @Transactional
    public void markDeadLetter(OutboxEvent event, String receiptJson, String detail) {
        int updated = jdbc.update("""
                UPDATE event_outbox
                SET status = 'DEAD_LETTER', receiver_receipt = ?::jsonb, lease_until = NULL,
                    last_error = ?, updated_at = now()
                WHERE event_id = ? AND status = 'SENDING' AND attempt_count = ?
                """, receiptJson, truncate(detail), event.eventId(), event.attemptCount());
        if (updated == 1 && "idea.accepted".equals(event.eventType()) && event.ideaId() != null) {
            jdbc.update("UPDATE idea SET handoff_status = 'FAILED' WHERE id = ?",
                    event.ideaId());
        }
    }

    @Transactional
    public void reschedule(OutboxEvent event, String detail) {
        int exponent = Math.min(Math.max(event.attemptCount() - 1, 0), 8);
        long delaySeconds = Math.min(300, 2L << exponent);
        jdbc.update("""
                UPDATE event_outbox
                SET status = 'PENDING', available_at = ?, lease_until = NULL,
                    last_error = ?, updated_at = now()
                WHERE event_id = ? AND status = 'SENDING' AND attempt_count = ?
                """, Timestamp.from(Instant.now().plusSeconds(delaySeconds)),
                truncate(detail), event.eventId(), event.attemptCount());
    }

    private static String truncate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.substring(0, Math.min(2000, value.length()));
    }
}
