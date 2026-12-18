package de.sdlc.lodestar.idea;

import de.sdlc.lodestar.audit.AuditWriter;
import de.sdlc.lodestar.intake.Submission;
import de.sdlc.lodestar.intake.SubmissionRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Service
public class IdeaService {

    private final IdeaRepository ideas;
    private final SubmissionRepository submissions;
    private final AuditWriter audit;
    private final JdbcTemplate jdbc;

    public IdeaService(IdeaRepository ideas, SubmissionRepository submissions, AuditWriter audit,
                       JdbcTemplate jdbc) {
        this.ideas = ideas;
        this.submissions = submissions;
        this.audit = audit;
        this.jdbc = jdbc;
    }

    @Transactional
    public Idea create(String actor, CreateIdeaRequest request) {
        if (new HashSet<>(request.submissionIds()).size() != request.submissionIds().size()) {
            throw new IllegalArgumentException("submissionIds must not contain duplicates");
        }
        if (jdbc.queryForObject("SELECT count(*) FROM portfolio WHERE id = ?",
                Integer.class, request.portfolioId()) == 0) {
            throw new IllegalArgumentException("Portfolio does not exist");
        }
        boolean hasExpectedOutcome = request.expectedMetric() != null
                || request.expectedBaseline() != null || request.expectedTarget() != null;
        if (hasExpectedOutcome && (blank(request.expectedMetric())
                || blank(request.expectedBaseline()) || blank(request.expectedTarget()))) {
            throw new IllegalArgumentException("Expected metric, baseline, and target must be provided together");
        }
        List<Submission> evidence = submissions.findAllById(request.submissionIds());
        if (evidence.size() != request.submissionIds().size()) {
            throw new IllegalArgumentException("One or more submissions do not exist");
        }
        if (evidence.stream().anyMatch(submission -> submission.getIdeaId() != null)) {
            throw new IllegalArgumentException("A submission can belong to only one idea");
        }

        UUID id = UUID.randomUUID();
        Idea idea = ideas.saveAndFlush(new Idea(id, "IDEA-" + id, request.portfolioId(),
                request.title().trim(), request.problem().trim(), blankToNull(request.targetGroup()),
                actor, Instant.now()));
        idea.setStatus("TRIAGED");
        if (hasExpectedOutcome) {
            idea.setExpectedOutcome(request.expectedMetric().trim(),
                    request.expectedBaseline().trim(), request.expectedTarget().trim());
        }
        for (Submission submission : evidence) {
            int assigned = jdbc.update("""
                    UPDATE submission SET idea_id = ?, status = 'TRIAGED'
                    WHERE id = ? AND idea_id IS NULL
                    """, id, submission.getId());
            if (assigned != 1) {
                throw new IllegalArgumentException("A submission can belong to only one idea");
            }
        }
        audit.append(idea.getIdeaRef(), "IDEA_CREATED", actor,
                "{\"submission_count\":" + evidence.size() + "}");
        return idea;
    }

    @Transactional(readOnly = true)
    public List<Idea> search(String status, String portfolioId) {
        return ideas.search(blankToNull(status), blankToNull(portfolioId), PageRequest.of(0, 100));
    }

    @Transactional(readOnly = true)
    public Idea find(UUID id) {
        return ideas.findById(id).orElseThrow(() -> new IdeaNotFoundException(id));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
