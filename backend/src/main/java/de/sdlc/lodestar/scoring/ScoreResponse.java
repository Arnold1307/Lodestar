package de.sdlc.lodestar.scoring;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;

public record ScoreResponse(
        String method,
        BigDecimal value,
        BigDecimal reach,
        BigDecimal impact,
        BigDecimal confidence,
        BigDecimal effort,
        int version,
        @JsonProperty("scored_by") String scoredBy,
        @JsonProperty("scored_at") Instant scoredAt) {

    public static ScoreResponse from(IdeaScore score) {
        return new ScoreResponse(score.getMethod(), score.getValue(), score.getReach(),
                score.getImpact(), score.getConfidence(), score.getEffort(), score.getVersion(),
                score.getScoredBy(), score.getScoredAt());
    }
}
