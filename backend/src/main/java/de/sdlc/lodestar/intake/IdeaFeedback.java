package de.sdlc.lodestar.intake;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;

/**
 * What submitters learn about the idea their submission became part of (A-8): the state and the
 * reason of the latest gate decision. It deliberately does not name who decided.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record IdeaFeedback(
        @JsonProperty("idea_ref") String ideaRef,
        String status,
        String reason,
        @JsonProperty("resubmit_on") LocalDate resubmitOn) {}
