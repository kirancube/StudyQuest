package com.studyquest.productivity.repository;

import com.studyquest.productivity.model.TimetableEntry;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TimetableEntryRepository extends JpaRepository<TimetableEntry, UUID> {

    @Query("select entry from TimetableEntry entry where entry.owner.id = :userId "
        + "and entry.activeFrom <= :through and entry.activeUntil >= :from "
        + "order by entry.dayOfWeek, entry.startTime")
    List<TimetableEntry> findActiveForRange(
        @Param("userId") UUID userId,
        @Param("from") LocalDate from,
        @Param("through") LocalDate through
    );

    @Query("select count(entry) > 0 from TimetableEntry entry where entry.owner.id = :userId "
        + "and entry.dayOfWeek = :dayOfWeek and entry.activeFrom <= :activeUntil and entry.activeUntil >= :activeFrom "
        + "and entry.startTime < :endTime and entry.endTime > :startTime")
    boolean overlaps(
        @Param("userId") UUID userId,
        @Param("dayOfWeek") DayOfWeek dayOfWeek,
        @Param("activeFrom") LocalDate activeFrom,
        @Param("activeUntil") LocalDate activeUntil,
        @Param("startTime") LocalTime startTime,
        @Param("endTime") LocalTime endTime
    );
}
