package de.sdlc.lodestar.decision;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DecisionRequest(
        @NotBlank @Pattern(regexp = "ACCEPTED|DEFERRED|REJECTED") String outcome,
        @NotBlank @Size(min = 20, max = 2000) String reason,
        @JsonProperty("resubmit_on")
        LocalDate resubmitOn) {}
