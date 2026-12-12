package com.studyquest.productivity.api;

import com.studyquest.productivity.model.TaskStatus;
import java.time.Instant;
import java.util.UUID;

public record StudyTaskResponse(
    UUID id,
    UUID semesterSubjectId,
    String title,
    String details,
    Instant dueAt,
    Instant reminderAt,
    TaskStatus status,
    Instant createdAt,
    Instant completedAt
) { }
