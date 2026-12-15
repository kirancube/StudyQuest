package com.studyquest.assessments.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StartExamAttemptResponse(
    UUID id,
    UUID assessmentId,
    String assessmentTitle,
    Instant startedAt,
    Instant expiresAt,
    List<AssessmentQuestionResponse> questions
) { }
