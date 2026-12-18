package de.sdlc.lodestar.scoring;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "idea_score")
public class IdeaScore {

    @Id
    private UUID id;

    @Column(name = "idea_id", nullable = false)
    private UUID ideaId;

    @Column(nullable = false, length = 20)
    private String method;

    @Column(precision = 14, scale = 2)
    private BigDecimal reach;

    @Column(precision = 4, scale = 2)
    private BigDecimal impact;

    @Column(precision = 5, scale = 2)
    private BigDecimal confidence;

    @Column(precision = 14, scale = 2)
    private BigDecimal effort;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal value;

    @Column(name = "scored_by", nullable = false, length = 255)
    private String scoredBy;

    @Column(name = "scored_at", nullable = false)
    private Instant scoredAt;

    @Column(nullable = false)
    private int version;

    protected IdeaScore() {}

    public IdeaScore(UUID id, UUID ideaId, RiceScoreRequest request, BigDecimal value,
                     String scoredBy, Instant scoredAt, int version) {
        this.id = id;
        this.ideaId = ideaId;
        this.method = "RICE";
        this.reach = request.reach();
        this.impact = request.impact();
        this.confidence = request.confidence();
        this.effort = request.effort();
        this.value = value;
        this.scoredBy = scoredBy;
        this.scoredAt = scoredAt;
        this.version = version;
    }

    public String getMethod() { return method; }
    public BigDecimal getReach() { return reach; }
    public BigDecimal getImpact() { return impact; }
    public BigDecimal getConfidence() { return confidence; }
    public BigDecimal getEffort() { return effort; }
    public BigDecimal getValue() { return value; }
    public String getScoredBy() { return scoredBy; }
    public Instant getScoredAt() { return scoredAt; }
    public int getVersion() { return version; }
}
