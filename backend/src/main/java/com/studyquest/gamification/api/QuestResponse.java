package com.studyquest.gamification.api;

import com.studyquest.gamification.model.QuestDifficulty;
import com.studyquest.gamification.model.QuestStatus;
import java.time.Instant;
import java.util.UUID;

public record QuestResponse(
    UUID id,
    String title,
    String subject,
    QuestDifficulty difficulty,
    QuestStatus status,
    int xpReward,
    Instant createdAt,
    Instant completedAt
) {
}
