package com.studyquest.gamification.api;

import com.studyquest.gamification.service.QuestService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/quests")
public class QuestController {

    private final QuestService questService;

    public QuestController(QuestService questService) {
        this.questService = questService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QuestResponse createQuest(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody CreateQuestRequest request
    ) {
        return questService.create(UUID.fromString(jwt.getSubject()), request);
    }

    @PostMapping("/{questId}/complete")
    public QuestResponse completeQuest(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID questId
    ) {
        return questService.complete(UUID.fromString(jwt.getSubject()), questId);
    }
}
