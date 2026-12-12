package com.studyquest.gamification.service;

import com.studyquest.gamification.api.CreateQuestRequest;
import com.studyquest.gamification.api.QuestResponse;
import com.studyquest.gamification.model.Quest;
import com.studyquest.gamification.model.QuestDifficulty;
import com.studyquest.gamification.model.QuestStatus;
import com.studyquest.gamification.model.XpLedgerEntry;
import com.studyquest.gamification.repository.QuestRepository;
import com.studyquest.gamification.repository.XpLedgerRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class QuestService {

    private final QuestRepository quests;
    private final XpLedgerRepository xpLedger;

    public QuestService(QuestRepository quests, XpLedgerRepository xpLedger) {
        this.quests = quests;
        this.xpLedger = xpLedger;
    }

    @Transactional
    public QuestResponse create(UUID userId, CreateQuestRequest request) {
        String title = request.title().trim();
        String subject = request.subject().trim();
        if (title.isBlank() || subject.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quest title and subject are required.");
        }

        int reward = switch (request.difficulty()) {
            case FOCUS -> 25;
            case CHALLENGE -> 50;
        };
        Quest quest = quests.save(new Quest(userId, title, subject, request.difficulty(), reward));
        return toResponse(quest);
    }

    @Transactional
    public QuestResponse complete(UUID userId, UUID questId) {
        Quest quest = quests.findOwnedQuestForUpdate(questId, userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Quest not found."));

        if (quest.getStatus() == QuestStatus.ACTIVE) {
            Instant completedAt = Instant.now();
            quest.complete(completedAt);
            xpLedger.save(new XpLedgerEntry(userId, quest.getId(), quest.getXpReward(), completedAt));
        }
        return toResponse(quest);
    }

    public QuestResponse toResponse(Quest quest) {
        return new QuestResponse(
            quest.getId(),
            quest.getTitle(),
            quest.getSubject(),
            quest.getDifficulty(),
            quest.getStatus(),
            quest.getXpReward(),
            quest.getCreatedAt(),
            quest.getCompletedAt()
        );
    }
}
