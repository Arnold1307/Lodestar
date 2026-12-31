package de.sdlc.lodestar.decision;

import de.sdlc.lodestar.idea.IdeaNotFoundException;
import io.github.arnold1307.rulewright.Modifies;
import io.github.arnold1307.rulewright.Requires;
import io.github.arnold1307.rulewright.Rule;
import io.github.arnold1307.rulewright.ThrowsWhen;

import java.util.UUID;

/**
 * What Gate G0 must do (specs/02-anforderungen.md, A-5, A-6, A-7, A-12).
 * Checked by DecisionContractTest. Changed only on explicit request, never to make a test pass.
 */
public interface DecisionContract {

    // Outcome and presence of the reason are validated by the API in DecisionRequest.
    @Requires({"{'ACCEPTED', 'DEFERRED', 'REJECTED'}.contains(#request.outcome)", "#request.reason != null"})
    @ThrowsWhen(id = "G0-1", text = "The idea exists",
            when = "!@ideaRepository.existsById(#ideaId)", exception = IdeaNotFoundException.class)
    @ThrowsWhen(id = "G0-2", text = "The reason has at least 20 characters without surrounding blanks (A-6)",
            when = "#request.reason.trim().length() < 20", exception = IllegalArgumentException.class)
    @ThrowsWhen(id = "G0-3", text = "Only a PRIORITIZED idea can be decided",
            when = "@jdbcTemplate.queryForObject('SELECT count(*) FROM idea WHERE id = ? AND status <> ''PRIORITIZED''', T(Integer), #ideaId) == 1",
            exception = IllegalArgumentException.class)
    @ThrowsWhen(id = "G0-4", text = "Deferring needs a resubmission date in the future (A-6)",
            when = "#request.outcome == 'DEFERRED' and (#request.resubmitOn == null or !#request.resubmitOn.isAfter(T(java.time.LocalDate).now()))",
            exception = IllegalArgumentException.class)
    @ThrowsWhen(id = "G0-5", text = "Only deferring has a resubmission date",
            when = "#request.outcome != 'DEFERRED' and #request.resubmitOn != null", exception = IllegalArgumentException.class)
    @ThrowsWhen(id = "G0-6", text = "Metric, baseline and target of the expected outcome are known (A-5)",
            when = "@jdbcTemplate.queryForObject('SELECT count(*) FROM idea WHERE id = ? AND (coalesce(trim(expected_metric), '''') = ''''"
                    + " OR coalesce(trim(expected_baseline), '''') = '''' OR coalesce(trim(expected_target), '''') = '''')', T(Integer), #ideaId) == 1",
            exception = IllegalArgumentException.class)
    @ThrowsWhen(id = "G0-7", text = "The idea has been scored",
            when = "@jdbcTemplate.queryForObject('SELECT count(*) FROM idea_score WHERE idea_id = ?', T(Integer), #ideaId) == 0 and @ideaRepository.existsById(#ideaId)",
            exception = IllegalArgumentException.class)
    @Rule(id = "G0-8", text = "The idea gets the outcome as its status",
            holds = "@ideaRepository.findById(#ideaId).get().status == #request.outcome and #result.status == #request.outcome"
                    + " and #result.outcome == #request.outcome and #result.resubmitOn == #request.resubmitOn")
    @Rule(id = "G0-9", text = "Exactly one decision is recorded with outcome, reason, date and who decided (A-6)",
            old = "@jdbcTemplate.queryForObject('SELECT count(*) FROM idea_decision', T(Integer))",
            holds = "@jdbcTemplate.queryForObject('SELECT count(*) FROM idea_decision', T(Integer)) == #old[0] + 1 and"
                    + " @jdbcTemplate.queryForObject('SELECT count(*) FROM idea_decision WHERE idea_id = ? AND outcome = ? AND reason = ?"
                    + " AND decided_by = ? AND resubmit_on IS NOT DISTINCT FROM CAST(? AS date)', T(Integer),"
                    + " #ideaId, #request.outcome, #request.reason.trim(), #actor, #request.resubmitOn) == 1")
    @Rule(id = "G0-10", text = "Accepting and rejecting put exactly one matching event into the outbox, deferring none (A-7)",
            old = "@jdbcTemplate.queryForObject('SELECT count(*) FROM event_outbox', T(Integer))",
            holds = "@jdbcTemplate.queryForObject('SELECT count(*) FROM event_outbox', T(Integer)) == #old[0] + (#request.outcome == 'DEFERRED' ? 0 : 1)"
                    + " and @jdbcTemplate.queryForObject('SELECT count(*) FROM event_outbox WHERE idea_id = ? AND event_type = ? AND payload->>''decided_by'' = ?',"
                    + " T(Integer), #ideaId, 'idea.' + #request.outcome.toLowerCase(), #actor) == (#request.outcome == 'DEFERRED' ? 0 : 1)")
    @Rule(id = "G0-11", text = "An accepted idea waits for its handoff",
            holds = "#request.outcome != 'ACCEPTED' or @ideaRepository.findById(#ideaId).get().handoffStatus == 'PENDING'")
    @Rule(id = "G0-12", text = "The answer names who scored last and who decided (A-6)",
            holds = "#result.decidedBy == #actor and"
                    + " #result.scoredBy == @ideaScoreRepository.findFirstByIdeaIdOrderByVersionDesc(#ideaId).get().scoredBy")
    @Rule(id = "G0-13", text = "Exactly one audit entry names who decided (A-12)",
            old = "@jdbcTemplate.queryForObject('SELECT count(*) FROM audit_entry WHERE action = ''G0_DECISION'' AND actor = ?', T(Integer), #actor)",
            holds = "@jdbcTemplate.queryForObject('SELECT count(*) FROM audit_entry WHERE action = ''G0_DECISION'' AND actor = ?', T(Integer), #actor)"
                    + " == #old[0] + 1")
    @Modifies({"idea_decision", "idea", "audit_entry", "audit_chain_head", "event_outbox"})
    DecisionResponse decide(UUID ideaId, String actor, DecisionRequest request);
}
