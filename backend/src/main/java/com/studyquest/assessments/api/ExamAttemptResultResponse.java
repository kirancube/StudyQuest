package com.studyquest.assessments.api;

import com.studyquest.assessments.model.AttemptStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ExamAttemptResultResponse(
    UUID id,
    UUID assessmentId,
    String assessmentTitle,
    AttemptStatus status,
    int earnedPoints,
    int maxPoints,
    int scorePercent,
    Instant finishedAt,
    List<ExamAnswerReviewResponse> answers
) { }
