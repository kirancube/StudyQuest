package com.studyquest.academics.api;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record AcademicYearResponse(
    UUID id,
    String name,
    LocalDate startDate,
    LocalDate endDate,
    Instant createdAt
) { }
