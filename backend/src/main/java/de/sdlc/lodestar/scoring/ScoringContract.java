package de.sdlc.lodestar.scoring;

import de.sdlc.lodestar.idea.IdeaNotFoundException;
import io.github.arnold1307.rulewright.Modifies;
import io.github.arnold1307.rulewright.Requires;
import io.github.arnold1307.rulewright.Rule;
import io.github.arnold1307.rulewright.ThrowsWhen;

import java.util.UUID;

/**
 * What RICE scoring must do (specs/02-anforderungen.md, A-4, A-12).
 * Checked by ScoringContractTest. Changed only on explicit request, never to make a test pass.
 */
public interface ScoringContract {

    // The ranges are the ones the API validates in RiceScoreRequest.
    @Requires({"#request.reach > 0", "#request.effort > 0",
            "#request.impact >= 0.25 and #request.impact <= 3", "#request.confidence >= 50 and #request.confidence <= 100"})
    @ThrowsWhen(id = "SCORE-1", text = "The idea exists",
            when = "!@ideaRepository.existsById(#ideaId)", exception = IdeaNotFoundException.class)
    @ThrowsWhen(id = "SCORE-2", text = "The portfolio of the idea uses RICE (A-4)",
            when = "@jdbcTemplate.queryForObject('SELECT count(*) FROM idea i JOIN portfolio p ON p.id = i.portfolio_id"
                    + " WHERE i.id = ? AND p.scoring_method <> ''RICE''', T(Integer), #ideaId) == 1",
            exception = IllegalArgumentException.class)
    @ThrowsWhen(id = "SCORE-8", text = "The value fits into idea_score.value, NUMERIC(18,4)",
            when = "#request.reach * #request.impact * #request.confidence"
                    + " >= #request.effort * 100 * new java.math.BigDecimal('99999999999999.99995')",
            exception = IllegalArgumentException.class)
    @ThrowsWhen(id = "SCORE-9", text = "An accepted or rejected idea is not scored again",
            when = "@jdbcTemplate.queryForObject('SELECT count(*) FROM idea WHERE id = ? AND status IN (''ACCEPTED'', ''REJECTED'')',"
                    + " T(Integer), #ideaId) == 1",
            exception = IllegalArgumentException.class)
    @Rule(id = "SCORE-3", text = "Value = reach x impact x confidence % / effort, rounded to 4 decimals (A-4)",
            holds = "(#result.value * #request.effort * 100 - #request.reach * #request.impact * #request.confidence).abs() * 200"
                    + " <= #request.effort")
    @Rule(id = "SCORE-4", text = "Every scoring adds exactly one new version (A-4)",
            old = "@jdbcTemplate.queryForObject('SELECT coalesce(max(version), 0) FROM idea_score WHERE idea_id = ?', T(Integer), #ideaId)",
            holds = "#result.version == #old[0] + 1 and"
                    + " @ideaScoreRepository.findFirstByIdeaIdOrderByVersionDesc(#ideaId).get().version == #old[0] + 1")
    @Rule(id = "SCORE-5", text = "The score keeps its inputs and who scored (A-4)",
            holds = "#result.scoredBy == #actor and #result.reach == #request.reach"
                    + " and #result.impact == #request.impact and #result.confidence == #request.confidence"
                    + " and #result.effort == #request.effort")
    @Rule(id = "SCORE-6", text = "The scored idea becomes PRIORITIZED",
            holds = "@ideaRepository.findById(#ideaId).get().status == 'PRIORITIZED'")
    @Rule(id = "SCORE-7", text = "Exactly one audit entry names who scored (A-12)",
            old = "@jdbcTemplate.queryForObject('SELECT count(*) FROM audit_entry WHERE action = ''IDEA_SCORED'' AND actor = ?', T(Integer), #actor)",
            holds = "@jdbcTemplate.queryForObject('SELECT count(*) FROM audit_entry WHERE action = ''IDEA_SCORED'' AND actor = ?', T(Integer), #actor)"
                    + " == #old[0] + 1")
    @Modifies({"idea_score", "idea", "audit_entry", "audit_chain_head"})
    IdeaScore scoreRice(UUID ideaId, String actor, RiceScoreRequest request);
}
