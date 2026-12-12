package com.studyquest.productivity.repository;

import com.studyquest.productivity.model.CalendarEvent;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CalendarEventRepository extends JpaRepository<CalendarEvent, UUID> {

    @Query("select distinct event from CalendarEvent event where event.owner.id = :userId "
        + "and ((event.startsAt < :to and event.endsAt > :from) "
        + "or (event.reminderAt >= :from and event.reminderAt < :to)) order by event.startsAt")
    List<CalendarEvent> findOverlappingRange(
        @Param("userId") UUID userId,
        @Param("from") Instant from,
        @Param("to") Instant to
    );
}
