# Contract DecisionContract

## decide(UUID ideaId, String actor, DecisionRequest request): DecisionResponse

- Requires: `{'ACCEPTED', 'DEFERRED', 'REJECTED'}.contains(#request.outcome)`
- Requires: `#request.reason != null`
- G0-1 The idea exists: `IdeaNotFoundException` when `!@ideaRepository.existsById(#ideaId)`
- G0-2 The reason has at least 20 characters without surrounding blanks (A-6): `IllegalArgumentException` when `#request.reason.trim().length() < 20`
- G0-3 Only a PRIORITIZED idea can be decided: `IllegalArgumentException` when `@jdbcTemplate.queryForObject('SELECT count(*) FROM idea WHERE id = ? AND status <> ''PRIORITIZED''', T(Integer), #ideaId) == 1`
- G0-4 Deferring needs a resubmission date in the future (A-6): `IllegalArgumentException` when `#request.outcome == 'DEFERRED' and (#request.resubmitOn == null or !#request.resubmitOn.isAfter(T(java.time.LocalDate).now()))`
- G0-5 Only deferring has a resubmission date: `IllegalArgumentException` when `#request.outcome != 'DEFERRED' and #request.resubmitOn != null`
- G0-6 Metric, baseline and target of the expected outcome are known (A-5): `IllegalArgumentException` when `@jdbcTemplate.queryForObject('SELECT count(*) FROM idea WHERE id = ? AND (coalesce(trim(expected_metric), '''') = '''' OR coalesce(trim(expected_baseline), '''') = '''' OR coalesce(trim(expected_target), '''') = '''')', T(Integer), #ideaId) == 1`
- G0-7 The idea has been scored: `IllegalArgumentException` when `@jdbcTemplate.queryForObject('SELECT count(*) FROM idea_score WHERE idea_id = ?', T(Integer), #ideaId) == 0 and @ideaRepository.existsById(#ideaId)`
- G0-8 The idea gets the outcome as its status: `@ideaRepository.findById(#ideaId).get().status == #request.outcome and #result.status == #request.outcome and #result.outcome == #request.outcome and #result.resubmitOn == #request.resubmitOn`
- G0-9 Exactly one decision is recorded with outcome, reason, date and who decided (A-6): `@jdbcTemplate.queryForObject('SELECT count(*) FROM idea_decision', T(Integer)) == old(@jdbcTemplate.queryForObject('SELECT count(*) FROM idea_decision', T(Integer))) + 1 and @jdbcTemplate.queryForObject('SELECT count(*) FROM idea_decision WHERE idea_id = ? AND outcome = ? AND reason = ? AND decided_by = ? AND resubmit_on IS NOT DISTINCT FROM CAST(? AS date)', T(Integer), #ideaId, #request.outcome, #request.reason.trim(), #actor, #request.resubmitOn) == 1`
- G0-10 Accepting and rejecting put exactly one matching event into the outbox, deferring none (A-7): `@jdbcTemplate.queryForObject('SELECT count(*) FROM event_outbox', T(Integer)) == old(@jdbcTemplate.queryForObject('SELECT count(*) FROM event_outbox', T(Integer))) + (#request.outcome == 'DEFERRED' ? 0 : 1) and @jdbcTemplate.queryForObject('SELECT count(*) FROM event_outbox WHERE idea_id = ? AND event_type = ? AND payload->>''decided_by'' = ?', T(Integer), #ideaId, 'idea.' + #request.outcome.toLowerCase(), #actor) == (#request.outcome == 'DEFERRED' ? 0 : 1)`
- G0-11 An accepted idea waits for its handoff: `#request.outcome != 'ACCEPTED' or @ideaRepository.findById(#ideaId).get().handoffStatus == 'PENDING'`
- G0-12 The answer names who scored last and who decided (A-6): `#result.decidedBy == #actor and #result.scoredBy == @ideaScoreRepository.findFirstByIdeaIdOrderByVersionDesc(#ideaId).get().scoredBy`
- G0-13 Exactly one audit entry names who decided (A-12): `@jdbcTemplate.queryForObject('SELECT count(*) FROM audit_entry WHERE action = ''G0_DECISION'' AND actor = ?', T(Integer), #actor) == old(@jdbcTemplate.queryForObject('SELECT count(*) FROM audit_entry WHERE action = ''G0_DECISION'' AND actor = ?', T(Integer), #actor)) + 1`
- Changes at most the tables: idea_decision, idea, audit_entry, audit_chain_head, event_outbox
