package com.studyquest.academics.api;

import com.studyquest.academics.model.ResourceType;
import java.time.Instant;
import java.util.UUID;

public record MaterialResponse(
    UUID id,
    String title,
    String url,
    ResourceType resourceType,
    Instant createdAt
) { }
