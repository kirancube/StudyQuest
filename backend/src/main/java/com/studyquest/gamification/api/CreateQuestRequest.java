package com.studyquest.gamification.api;

import com.studyquest.gamification.model.QuestDifficulty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateQuestRequest(
    @NotBlank @Size(max = 120) String title,
    @NotBlank @Size(max = 80) String subject,
    @NotNull QuestDifficulty difficulty
) {
}
