package com.studyquest.gamification.repository;

import com.studyquest.gamification.model.Quest;
import com.studyquest.gamification.model.QuestStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestRepository extends JpaRepository<Quest, UUID> {

    List<Quest> findTop8ByUserIdOrderByCreatedAtDesc(UUID userId);

    long countByUserIdAndStatus(UUID userId, QuestStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select quest from Quest quest where quest.id = :questId and quest.userId = :userId")
    Optional<Quest> findOwnedQuestForUpdate(
        @Param("questId") UUID questId,
        @Param("userId") UUID userId
    );
}
