package com.studyquest.gamification.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "quests")
public class Quest {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 80)
    private String subject;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private QuestDifficulty difficulty;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private QuestStatus status;

    @Column(name = "xp_reward", nullable = false)
    private int xpReward;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected Quest() {
    }

    public Quest(UUID userId, String title, String subject, QuestDifficulty difficulty, int xpReward) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.title = title;
        this.subject = subject;
        this.difficulty = difficulty;
        this.status = QuestStatus.ACTIVE;
        this.xpReward = xpReward;
        this.createdAt = Instant.now();
    }

    public void complete(Instant completedAt) {
        this.status = QuestStatus.COMPLETED;
        this.completedAt = completedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getTitle() {
        return title;
    }

    public String getSubject() {
        return subject;
    }

    public QuestDifficulty getDifficulty() {
        return difficulty;
    }

    public QuestStatus getStatus() {
        return status;
    }

    public int getXpReward() {
        return xpReward;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}
