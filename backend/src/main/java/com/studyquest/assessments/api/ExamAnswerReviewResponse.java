package com.studyquest.assessments.api;

import java.util.UUID;

public record ExamAnswerReviewResponse(
    UUID questionId,
    String prompt,
    UUID selectedOptionId,
    String selectedOptionText,
    UUID correctOptionId,
    String correctOptionText,
    boolean correct,
    int pointsAwarded,
    int maxPoints
) { }
