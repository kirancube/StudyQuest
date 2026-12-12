package com.studyquest.academics.api;

import java.util.List;
import java.util.UUID;

public record SubjectDetailResponse(
    UUID id,
    UUID semesterSubjectId,
    String name,
    String code,
    String color,
    List<SyllabusTopicResponse> syllabusTopics,
    List<MaterialResponse> materials
) { }
