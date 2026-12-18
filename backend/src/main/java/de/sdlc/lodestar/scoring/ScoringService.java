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
public class ScoringService {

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

    @Transactional
    public IdeaScore scoreRice(UUID ideaId, String actor, RiceScoreRequest request) {
        Idea idea = ideas.findByIdForUpdate(ideaId).orElseThrow(() -> new IdeaNotFoundException(ideaId));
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
        IdeaScore score = scores.save(new IdeaScore(UUID.randomUUID(), ideaId, request, value,
                actor, Instant.now(), version));
        idea.setStatus("PRIORITIZED");
        audit.append(idea.getIdeaRef(), "IDEA_SCORED",
                actor, "{\"method\":\"RICE\",\"value\":" + value.toPlainString() + ",\"version\":" + version + "}");
        return score;
    }
}
