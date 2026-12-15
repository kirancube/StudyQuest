package com.studyquest.assessments.api;

import com.studyquest.assessments.model.AssessmentType;
import com.studyquest.assessments.model.AttemptStatus;
import java.time.Instant;
import java.util.UUID;

public record ExamAttemptHistoryResponse(
    UUID id,
    UUID assessmentId,
    String assessmentTitle,
    AssessmentType assessmentType,
    AttemptStatus status,
    int earnedPoints,
    int maxPoints,
    int scorePercent,
    Instant startedAt,
    Instant finishedAt
) { }
