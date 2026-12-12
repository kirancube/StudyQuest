package com.studyquest.gamification.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "xp_ledger", uniqueConstraints = @UniqueConstraint(name = "uq_xp_ledger_quest", columnNames = "quest_id"))
public class XpLedgerEntry {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "quest_id", nullable = false, unique = true)
    private UUID questId;

    @Column(nullable = false)
    private int points;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected XpLedgerEntry() {
    }

    public XpLedgerEntry(UUID userId, UUID questId, int points, Instant createdAt) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.questId = questId;
        this.points = points;
        this.createdAt = createdAt;
    }
}
