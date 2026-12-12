package com.studyquest.gamification.repository;

import com.studyquest.gamification.model.XpLedgerEntry;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface XpLedgerRepository extends JpaRepository<XpLedgerEntry, UUID> {

    @Query("select coalesce(sum(entry.points), 0) from XpLedgerEntry entry where entry.userId = :userId")
    long sumPointsByUserId(@Param("userId") UUID userId);
}
