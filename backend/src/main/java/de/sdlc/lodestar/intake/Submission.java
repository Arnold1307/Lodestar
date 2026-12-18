package de.sdlc.lodestar.intake;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "submission")
public class Submission {

    @Id
    private UUID id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 10_000)
    private String problem;

    @Column(name = "target_group", length = 250)
    private String targetGroup;

    @Column(nullable = false, length = 20)
    private String source;

    @Column(name = "author_id", nullable = false, length = 255)
    private String authorId;

    @Column(name = "idea_id")
    private UUID ideaId;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Submission() {}

    public Submission(UUID id, String title, String problem, String targetGroup,
                      SubmissionSource source, String authorId, Instant createdAt) {
        this.id = id;
        this.title = title;
        this.problem = problem;
        this.targetGroup = targetGroup;
        this.source = source.wireValue();
        this.authorId = authorId;
        this.status = "RECEIVED";
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getProblem() {
        return problem;
    }

    public String getTargetGroup() {
        return targetGroup;
    }

    public String getSource() {
        return source;
    }

    public String getAuthorId() {
        return authorId;
    }

    public UUID getIdeaId() {
        return ideaId;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
