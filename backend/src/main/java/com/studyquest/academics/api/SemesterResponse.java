package com.studyquest.academics.api;

import java.time.LocalDate;
import java.util.UUID;

public record SemesterResponse(
    UUID id,
    UUID academicYearId,
    String name,
    LocalDate startDate,
    LocalDate endDate,
    long subjectCount
) { }
