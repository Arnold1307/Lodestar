package de.sdlc.lodestar.idea;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreateIdeaRequest(
        @JsonProperty("portfolio_id")
        @NotBlank @Size(max = 100) String portfolioId,
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 10_000) String problem,
        @JsonProperty("target_group")
        @Size(max = 250) String targetGroup,
        @JsonProperty("expected_metric")
        @Size(max = 200) String expectedMetric,
        @JsonProperty("expected_baseline")
        @Size(max = 200) String expectedBaseline,
        @JsonProperty("expected_target")
        @Size(max = 200) String expectedTarget,
        @JsonProperty("submission_ids")
        @NotEmpty List<UUID> submissionIds) {}
