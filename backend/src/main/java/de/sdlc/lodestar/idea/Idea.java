package de.sdlc.lodestar.idea;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "idea")
public class Idea {

    @Id
    private UUID id;

    @Column(name = "idea_ref", nullable = false, unique = true, length = 50)
    private String ideaRef;

    @Column(name = "portfolio_id", nullable = false, length = 100)
    private String portfolioId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 10_000)
    private String problem;

    @Column(name = "target_group", length = 250)
    private String targetGroup;

    @Column(name = "expected_metric", length = 200)
    private String expectedMetric;

    @Column(name = "expected_baseline", length = 200)
    private String expectedBaseline;

    @Column(name = "expected_target", length = 200)
    private String expectedTarget;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "handoff_status", nullable = false, length = 20)
    private String handoffStatus = "NOT_REQUIRED";

    @Column(name = "created_by", nullable = false, length = 255)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Idea() {}

    public Idea(UUID id, String ideaRef, String portfolioId, String title, String problem,
                String targetGroup, String createdBy, Instant createdAt) {
        this.id = id;
        this.ideaRef = ideaRef;
        this.portfolioId = portfolioId;
        this.title = title;
        this.problem = problem;
        this.targetGroup = targetGroup;
        this.status = "PROPOSED";
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public void setExpectedOutcome(String metric, String baseline, String target) {
        this.expectedMetric = metric;
        this.expectedBaseline = baseline;
        this.expectedTarget = target;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setHandoffStatus(String handoffStatus) {
        this.handoffStatus = handoffStatus;
    }

    public UUID getId() { return id; }
    public String getIdeaRef() { return ideaRef; }
    public String getPortfolioId() { return portfolioId; }
    public String getTitle() { return title; }
    public String getProblem() { return problem; }
    public String getTargetGroup() { return targetGroup; }
    public String getExpectedMetric() { return expectedMetric; }
    public String getExpectedBaseline() { return expectedBaseline; }
    public String getExpectedTarget() { return expectedTarget; }
    public String getStatus() { return status; }
    public String getHandoffStatus() { return handoffStatus; }
    public String getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
