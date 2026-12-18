package de.sdlc.lodestar.decision;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public record DecisionResponse(
        String outcome,
        String status,
        @JsonProperty("scored_by") String scoredBy,
        @JsonProperty("decided_by") String decidedBy,
        @JsonProperty("handoff_status") String handoffStatus,
        @JsonProperty("resubmit_on") LocalDate resubmitOn) {}
