package de.sdlc.lodestar.idea;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record IdeaResponse(
        UUID id,
        @JsonProperty("idea_ref") String ideaRef,
        @JsonProperty("portfolio_id") String portfolioId,
        String title,
        String problem,
        @JsonProperty("target_group") String targetGroup,
        String status,
        @JsonProperty("handoff_status") String handoffStatus) {

    static IdeaResponse from(Idea idea) {
        return new IdeaResponse(idea.getId(), idea.getIdeaRef(), idea.getPortfolioId(),
                idea.getTitle(), idea.getProblem(), idea.getTargetGroup(), idea.getStatus(),
                idea.getHandoffStatus());
    }
}
