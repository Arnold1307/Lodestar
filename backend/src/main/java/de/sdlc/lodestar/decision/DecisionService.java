package de.sdlc.lodestar.decision;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import de.sdlc.lodestar.audit.AuditWriter;
import de.sdlc.lodestar.handoff.OutboxWriter;
import de.sdlc.lodestar.idea.Idea;
import de.sdlc.lodestar.idea.IdeaNotFoundException;
import de.sdlc.lodestar.idea.IdeaRepository;
import de.sdlc.lodestar.scoring.IdeaScore;
import de.sdlc.lodestar.scoring.IdeaScoreRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

@Service
public class DecisionService implements DecisionContract {

    private final IdeaRepository ideas;
    private final IdeaScoreRepository scores;
    private final JdbcTemplate jdbc;
    private final AuditWriter audit;
    private final OutboxWriter outbox;
    private final ObjectMapper objectMapper;

    public DecisionService(IdeaRepository ideas, IdeaScoreRepository scores, JdbcTemplate jdbc,
                           AuditWriter audit, OutboxWriter outbox, ObjectMapper objectMapper) {
        this.ideas = ideas;
        this.scores = scores;
        this.jdbc = jdbc;
        this.audit = audit;
        this.outbox = outbox;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public DecisionResponse decide(UUID ideaId, String actor, DecisionRequest request) {
        Idea idea = ideas.findByIdForUpdate(ideaId).orElseThrow(() -> new IdeaNotFoundException(ideaId));
        String reason = request.reason().trim();
        if (reason.length() < 20) {
            throw new IllegalArgumentException("Decision reason must contain at least 20 characters");
        }
        if (!"PRIORITIZED".equals(idea.getStatus())) {
            throw new IllegalArgumentException("Only a PRIORITIZED idea can pass Gate G0");
        }
        LocalDate resubmitOn = request.resubmitOn();
        if ("DEFERRED".equals(request.outcome())
                && (resubmitOn == null || !resubmitOn.isAfter(LocalDate.now()))) {
            throw new IllegalArgumentException("DEFERRED decisions require a future resubmitOn date");
        }
        if (!"DEFERRED".equals(request.outcome()) && resubmitOn != null) {
            throw new IllegalArgumentException("resubmitOn is only valid for DEFERRED decisions");
        }
        if (blank(idea.getExpectedMetric(), idea.getExpectedBaseline(), idea.getExpectedTarget())) {
            throw new IllegalArgumentException("Gate G0 requires an expected metric, baseline, and target");
        }

        IdeaScore score = scores.findFirstByIdeaIdOrderByVersionDesc(ideaId)
                .orElseThrow(() -> new IllegalArgumentException("A current score is required for Gate G0"));
        Instant decidedAt = Instant.now();
        jdbc.update("""
                INSERT INTO idea_decision (id, idea_id, outcome, reason, decided_by, decided_at, resubmit_on)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, UUID.randomUUID(), ideaId, request.outcome(), reason, actor,
                Timestamp.from(decidedAt), resubmitOn);
        idea.setStatus(request.outcome());
        String details = json(Map.of("outcome", request.outcome(), "reason", reason));
        audit.append(idea.getIdeaRef(), "G0_DECISION", actor, details);

        String handoffStatus = "NOT_REQUIRED";
        if ("ACCEPTED".equals(request.outcome())) {
            idea.setHandoffStatus("PENDING");
            outbox.enqueue(ideaId, "idea.accepted", Map.of(
                    "idea_ref", idea.getIdeaRef(),
                    "title", idea.getTitle(),
                    "problem", idea.getProblem(),
                    "target_group", idea.getTargetGroup() == null ? "" : idea.getTargetGroup(),
                    "expected_outcome", Map.of("metric", idea.getExpectedMetric(),
                            "baseline", idea.getExpectedBaseline(), "target", idea.getExpectedTarget()),
                    "score", Map.of("method", score.getMethod(), "value", score.getValue(),
                            "version", score.getVersion(),
                            "inputs", Map.of("reach", score.getReach(), "impact", score.getImpact(),
                                    "confidence", score.getConfidence(), "effort", score.getEffort())),
                    "submission_count", jdbc.queryForObject(
                            "SELECT count(*) FROM submission WHERE idea_id = ?", Integer.class, ideaId),
                    "decided_by", actor,
                    "decision_reason", reason,
                    "links", new String[0]));
            handoffStatus = "PENDING";
        } else if ("REJECTED".equals(request.outcome())) {
            outbox.enqueue(ideaId, "idea.rejected", Map.of(
                    "idea_ref", idea.getIdeaRef(),
                    "decided_by", actor,
                    "decision_reason", reason));
            handoffStatus = "PENDING";
        }
        return new DecisionResponse(request.outcome(), idea.getStatus(), score.getScoredBy(),
                actor, handoffStatus, resubmitOn);
    }

    private String json(Map<String, ?> values) {
        try {
            return objectMapper.writeValueAsString(values);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Could not serialize audit details", exception);
        }
    }

    private static boolean blank(String... values) {
        for (String value : values) {
            if (value == null || value.isBlank()) return true;
        }
        return false;
    }
}
