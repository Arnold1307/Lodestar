package de.sdlc.lodestar.scoring;

import de.sdlc.lodestar.audit.AuditWriter;
import de.sdlc.lodestar.idea.Idea;
import de.sdlc.lodestar.idea.IdeaNotFoundException;
import de.sdlc.lodestar.idea.IdeaRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

@Service
public class ScoringService implements ScoringContract {

    /** Largest value idea_score.value NUMERIC(18,4) can hold. */
    private static final BigDecimal MAX_VALUE = new BigDecimal("99999999999999.9999");

    private final IdeaRepository ideas;
    private final IdeaScoreRepository scores;
    private final JdbcTemplate jdbc;
    private final AuditWriter audit;

    public ScoringService(IdeaRepository ideas, IdeaScoreRepository scores, JdbcTemplate jdbc, AuditWriter audit) {
        this.ideas = ideas;
        this.scores = scores;
        this.jdbc = jdbc;
        this.audit = audit;
    }

    @Override
    @Transactional
    public IdeaScore scoreRice(UUID ideaId, String actor, RiceScoreRequest request) {
        Idea idea = ideas.findByIdForUpdate(ideaId).orElseThrow(() -> new IdeaNotFoundException(ideaId));
        if ("ACCEPTED".equals(idea.getStatus()) || "REJECTED".equals(idea.getStatus())) {
            throw new IllegalArgumentException("An accepted or rejected idea cannot be scored again");
        }
        String method = jdbc.queryForObject("SELECT scoring_method FROM portfolio WHERE id = ?",
                String.class, idea.getPortfolioId());
        if (!"RICE".equals(method)) {
            throw new IllegalArgumentException("This portfolio does not use RICE scoring");
        }
        int version = scores.findFirstByIdeaIdOrderByVersionDesc(ideaId)
                .map(score -> score.getVersion() + 1).orElse(1);
        BigDecimal value = request.reach().multiply(request.impact())
                .multiply(request.confidence()).divide(new BigDecimal("100"), 8, RoundingMode.HALF_UP)
                .divide(request.effort(), 4, RoundingMode.HALF_UP);
        if (value.compareTo(MAX_VALUE) > 0) {
            throw new IllegalArgumentException("The RICE value is too large; check reach and effort");
        }
        IdeaScore score = scores.save(new IdeaScore(UUID.randomUUID(), ideaId, request, value,
                actor, Instant.now(), version));
        idea.setStatus("PRIORITIZED");
        audit.append(idea.getIdeaRef(), "IDEA_SCORED",
                actor, "{\"method\":\"RICE\",\"value\":" + value.toPlainString() + ",\"version\":" + version + "}");
        return score;
    }
}
