package de.sdlc.lodestar.intake;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class SubmissionService {

    private final SubmissionRepository repository;
    private final JdbcTemplate jdbc;

    public SubmissionService(SubmissionRepository repository, JdbcTemplate jdbc) {
        this.repository = repository;
        this.jdbc = jdbc;
    }

    @Transactional
    public Submission create(String authorId, CreateSubmissionRequest request) {
        SubmissionSource source = SubmissionSource.parse(request.source());
        return repository.save(new Submission(
                UUID.randomUUID(),
                request.title().trim(),
                request.problem().trim(),
                blankToNull(request.targetGroup()),
                source,
                authorId,
                Instant.now()));
    }

    @Transactional(readOnly = true)
    public List<Submission> findMine(String authorId) {
        return repository.findByAuthorIdOrderByCreatedAtDesc(authorId);
    }

    /** State and latest decision of the ideas behind a person's own submissions, by submission id. */
    @Transactional(readOnly = true)
    public Map<UUID, IdeaFeedback> findFeedback(String authorId) {
        Map<UUID, IdeaFeedback> feedback = new HashMap<>();
        jdbc.query("""
                SELECT s.id, i.idea_ref, i.status, d.reason, d.resubmit_on
                FROM submission s
                JOIN idea i ON i.id = s.idea_id
                LEFT JOIN LATERAL (
                    SELECT outcome, reason, resubmit_on FROM idea_decision
                    WHERE idea_id = i.id ORDER BY decided_at DESC LIMIT 1
                ) d ON d.outcome = i.status
                WHERE s.author_id = ?
                """, row -> {
            feedback.put(row.getObject("id", UUID.class), new IdeaFeedback(
                    row.getString("idea_ref"), row.getString("status"),
                    row.getString("reason"), row.getObject("resubmit_on", LocalDate.class)));
        }, authorId);
        return feedback;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
