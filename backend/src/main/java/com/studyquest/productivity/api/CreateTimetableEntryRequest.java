package com.studyquest.productivity.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record CreateTimetableEntryRequest(
    @NotBlank @Size(max = 120) String title,
    @Size(max = 120) String location,
    UUID semesterSubjectId,
    @NotNull DayOfWeek dayOfWeek,
    @NotNull LocalTime startTime,
    @NotNull LocalTime endTime,
    @NotNull LocalDate activeFrom,
    @NotNull LocalDate activeUntil
) { }
