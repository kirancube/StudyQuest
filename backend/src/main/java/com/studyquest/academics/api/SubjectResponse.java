package com.studyquest.academics.api;

import java.util.UUID;

public record SubjectResponse(
    UUID id,
    UUID semesterSubjectId,
    String name,
    String code,
    String color
) { }
