package de.sdlc.lodestar.audit;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class AuditReader {

    private final JdbcTemplate jdbc;

    public AuditReader(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<AuditEntryResponse> forObject(String objectRef) {
        List<AuditEntryResponse> matching = new ArrayList<>();
        List<AuditEntryResponse> chain = jdbc.query("""
                SELECT id, object_ref, action, actor, occurred_at, details, prev_hash, hash
                FROM audit_entry ORDER BY sequence_no
                """, (row, index) -> new AuditEntryResponse(
                row.getObject("id", UUID.class),
                row.getString("object_ref"),
                row.getString("action"),
                row.getString("actor"),
                row.getTimestamp("occurred_at").toInstant(),
                row.getString("details"),
                row.getString("prev_hash"),
                row.getString("hash")));

        String previousHash = null;
        for (AuditEntryResponse entry : chain) {
            if (!equalsNullable(previousHash, entry.previousHash())
                    || !AuditHasher.hash(entry.id(), entry.objectRef(), entry.action(), entry.actor(),
                    entry.occurredAt(), entry.details(), entry.previousHash()).equals(entry.hash())) {
                throw new AuditIntegrityException();
            }
            if (entry.objectRef().equals(objectRef)) {
                matching.add(entry);
            }
            previousHash = entry.hash();
        }
        return List.copyOf(matching);
    }

    private static boolean equalsNullable(String left, String right) {
        return left == null ? right == null : left.equals(right);
    }
}
