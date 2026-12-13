package com.studyquest.assessments.api;

import com.studyquest.assessments.model.AssessmentType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AssessmentDetailResponse(
    UUID id,
    UUID semesterSubjectId,
    String title,
    AssessmentType type,
    int durationMinutes,
    int questionCount,
    Instant createdAt,
    List<AssessmentQuestionResponse> questions
) { }
