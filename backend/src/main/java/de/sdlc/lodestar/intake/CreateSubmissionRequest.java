package de.sdlc.lodestar.intake;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateSubmissionRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 10_000) String problem,
        @JsonProperty("target_group")
        @Size(max = 250) String targetGroup,
        @Pattern(regexp = "formular|api|email|phoenix|tidemark")
        @Size(max = 20) String source) {}
