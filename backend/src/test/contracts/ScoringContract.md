# Contract ScoringContract

## scoreRice(UUID ideaId, String actor, RiceScoreRequest request): IdeaScore

- Requires: `#request.reach > 0`
- Requires: `#request.effort > 0`
- Requires: `#request.impact >= 0.25 and #request.impact <= 3`
- Requires: `#request.confidence >= 50 and #request.confidence <= 100`
- SCORE-1 The idea exists: `IdeaNotFoundException` when `!@ideaRepository.existsById(#ideaId)`
- SCORE-2 The portfolio of the idea uses RICE (A-4): `IllegalArgumentException` when `@jdbcTemplate.queryForObject('SELECT count(*) FROM idea i JOIN portfolio p ON p.id = i.portfolio_id WHERE i.id = ? AND p.scoring_method <> ''RICE''', T(Integer), #ideaId) == 1`
- SCORE-8 The value fits into idea_score.value, NUMERIC(18,4): `IllegalArgumentException` when `#request.reach * #request.impact * #request.confidence >= #request.effort * 100 * new java.math.BigDecimal('99999999999999.99995')`
- SCORE-9 An accepted or rejected idea is not scored again: `IllegalArgumentException` when `@jdbcTemplate.queryForObject('SELECT count(*) FROM idea WHERE id = ? AND status IN (''ACCEPTED'', ''REJECTED'')', T(Integer), #ideaId) == 1`
- SCORE-3 Value = reach x impact x confidence % / effort, rounded to 4 decimals (A-4): `(#result.value * #request.effort * 100 - #request.reach * #request.impact * #request.confidence).abs() * 200 <= #request.effort`
- SCORE-4 Every scoring adds exactly one new version (A-4): `#result.version == old(@jdbcTemplate.queryForObject('SELECT coalesce(max(version), 0) FROM idea_score WHERE idea_id = ?', T(Integer), #ideaId)) + 1 and @ideaScoreRepository.findFirstByIdeaIdOrderByVersionDesc(#ideaId).get().version == old(@jdbcTemplate.queryForObject('SELECT coalesce(max(version), 0) FROM idea_score WHERE idea_id = ?', T(Integer), #ideaId)) + 1`
- SCORE-5 The score keeps its inputs and who scored (A-4): `#result.scoredBy == #actor and #result.reach == #request.reach and #result.impact == #request.impact and #result.confidence == #request.confidence and #result.effort == #request.effort`
- SCORE-6 The scored idea becomes PRIORITIZED: `@ideaRepository.findById(#ideaId).get().status == 'PRIORITIZED'`
- SCORE-7 Exactly one audit entry names who scored (A-12): `@jdbcTemplate.queryForObject('SELECT count(*) FROM audit_entry WHERE action = ''IDEA_SCORED'' AND actor = ?', T(Integer), #actor) == old(@jdbcTemplate.queryForObject('SELECT count(*) FROM audit_entry WHERE action = ''IDEA_SCORED'' AND actor = ?', T(Integer), #actor)) + 1`
- Changes at most the tables: idea_score, idea, audit_entry, audit_chain_head
