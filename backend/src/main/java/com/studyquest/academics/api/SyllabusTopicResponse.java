package com.studyquest.academics.api;

import java.time.Instant;
import java.util.UUID;

public record SyllabusTopicResponse(
    UUID id,
    String title,
    int sortOrder,
    boolean completed,
    Instant createdAt,
    Instant completedAt
) { }
