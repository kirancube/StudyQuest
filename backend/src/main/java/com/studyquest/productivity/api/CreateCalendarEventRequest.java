package com.studyquest.productivity.api;

import com.studyquest.productivity.model.CalendarEventType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public record CreateCalendarEventRequest(
    @NotBlank @Size(max = 140) String title,
    @Size(max = 2000) String details,
    @NotNull CalendarEventType eventType,
    UUID semesterSubjectId,
    @NotNull Instant startsAt,
    @NotNull Instant endsAt,
    Instant reminderAt
) { }
