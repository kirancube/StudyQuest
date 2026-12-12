package com.studyquest.productivity.api;

import com.studyquest.productivity.model.CalendarEventType;
import java.time.Instant;
import java.util.UUID;

public record CalendarEventResponse(
    UUID id,
    UUID semesterSubjectId,
    String title,
    String details,
    CalendarEventType eventType,
    Instant startsAt,
    Instant endsAt,
    Instant reminderAt,
    Instant createdAt
) { }
