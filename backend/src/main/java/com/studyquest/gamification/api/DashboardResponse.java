package com.studyquest.gamification.api;

import java.util.List;

public record DashboardResponse(
    String displayName,
    int level,
    long totalXp,
    int xpIntoLevel,
    int xpToNextLevel,
    int progressPercent,
    long activeQuests,
    long completedQuests,
    List<QuestResponse> recentQuests
) {
}
