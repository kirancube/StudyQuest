package com.studyquest.assessments.model;

import com.studyquest.auth.model.UserAccount;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "exam_attempts")
public class ExamAttempt {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id", nullable = false)
    private Assessment assessment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount owner;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AttemptStatus status;

    @Column(name = "earned_points", nullable = false)
    private int earnedPoints;

    @Column(name = "max_points", nullable = false)
    private int maxPoints;

    protected ExamAttempt() {
    }

    public ExamAttempt(
        Assessment assessment,
        UserAccount owner,
        Instant startedAt,
        Instant expiresAt,
        int maxPoints
    ) {
        this.id = UUID.randomUUID();
        this.assessment = assessment;
        this.owner = owner;
        this.startedAt = startedAt;
        this.expiresAt = expiresAt;
        this.status = AttemptStatus.IN_PROGRESS;
        this.maxPoints = maxPoints;
    }

    public void submit(int earnedPoints, Instant finishedAt) {
        this.status = AttemptStatus.SUBMITTED;
        this.earnedPoints = earnedPoints;
        this.finishedAt = finishedAt;
    }

    public void timeOut(Instant finishedAt) {
        this.status = AttemptStatus.TIMED_OUT;
        this.finishedAt = finishedAt;
    }

    public UUID getId() { return id; }
    public Assessment getAssessment() { return assessment; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public AttemptStatus getStatus() { return status; }
    public int getEarnedPoints() { return earnedPoints; }
    public int getMaxPoints() { return maxPoints; }
}
