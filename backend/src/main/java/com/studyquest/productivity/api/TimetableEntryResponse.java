package com.studyquest.productivity.api;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record TimetableEntryResponse(
    UUID id,
    UUID semesterSubjectId,
    String title,
    String location,
    DayOfWeek dayOfWeek,
    LocalTime startTime,
    LocalTime endTime,
    LocalDate activeFrom,
    LocalDate activeUntil,
    Instant createdAt
) { }
