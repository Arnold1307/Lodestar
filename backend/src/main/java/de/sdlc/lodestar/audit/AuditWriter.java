package de.sdlc.lodestar.audit;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Component
public class AuditWriter {

    private final JdbcTemplate jdbc;

    public AuditWriter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void append(String objectRef, String action, String actor, String details) {
        String previousHash = jdbc.queryForObject(
                "SELECT current_hash FROM audit_chain_head WHERE id = 1 FOR UPDATE",
                String.class);
        UUID id = UUID.randomUUID();
        Instant occurredAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        String hash = AuditHasher.hash(id, objectRef, action, actor, occurredAt, details, previousHash);
        jdbc.update("""
                INSERT INTO audit_entry (id, object_ref, action, actor, occurred_at, details, prev_hash, hash)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, id, objectRef, action, actor, Timestamp.from(occurredAt), details, previousHash, hash);
        jdbc.update("UPDATE audit_chain_head SET current_hash = ? WHERE id = 1", hash);
    }

}
