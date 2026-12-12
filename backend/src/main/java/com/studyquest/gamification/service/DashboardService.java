package com.studyquest.gamification.service;

import com.studyquest.auth.model.UserAccount;
import com.studyquest.auth.repository.UserAccountRepository;
import com.studyquest.gamification.api.DashboardResponse;
import com.studyquest.gamification.model.QuestStatus;
import com.studyquest.gamification.repository.QuestRepository;
import com.studyquest.gamification.repository.XpLedgerRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DashboardService {

    private static final int XP_PER_LEVEL = 300;

    private final UserAccountRepository users;
    private final QuestRepository quests;
    private final XpLedgerRepository xpLedger;
    private final QuestService questService;

    public DashboardService(
        UserAccountRepository users,
        QuestRepository quests,
        XpLedgerRepository xpLedger,
        QuestService questService
    ) {
        this.users = users;
        this.quests = quests;
        this.xpLedger = xpLedger;
        this.questService = questService;
    }

    @Transactional(readOnly = true)
    public DashboardResponse load(UUID userId) {
        UserAccount user = users.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
        long totalXp = xpLedger.sumPointsByUserId(userId);
        int xpIntoLevel = (int) (totalXp % XP_PER_LEVEL);
        return new DashboardResponse(
            user.getDisplayName(),
            (int) (totalXp / XP_PER_LEVEL) + 1,
            totalXp,
            xpIntoLevel,
            XP_PER_LEVEL - xpIntoLevel,
            xpIntoLevel * 100 / XP_PER_LEVEL,
            quests.countByUserIdAndStatus(userId, QuestStatus.ACTIVE),
            quests.countByUserIdAndStatus(userId, QuestStatus.COMPLETED),
            quests.findTop8ByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(questService::toResponse)
                .toList()
        );
    }
}
