package de.sdlc.lodestar.intake;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

public record SubmissionResponse(
        UUID id,
        String title,
        String problem,
        @JsonProperty("target_group") String targetGroup,
        String source,
        String status,
        @JsonProperty("submitted_at") Instant submittedAt,
        @JsonInclude(JsonInclude.Include.NON_NULL) IdeaFeedback idea) {

    static SubmissionResponse from(Submission submission, IdeaFeedback idea) {
        return new SubmissionResponse(
                submission.getId(),
                submission.getTitle(),
                submission.getProblem(),
                submission.getTargetGroup(),
                submission.getSource(),
                submission.getStatus(),
                submission.getCreatedAt(),
                idea);
    }
}
