package com.studyquest.productivity.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public record CreateStudyTaskRequest(
    @NotBlank @Size(max = 140) String title,
    @Size(max = 2000) String details,
    UUID semesterSubjectId,
    @NotNull Instant dueAt,
    Instant reminderAt
) { }
