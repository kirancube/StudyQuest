package com.studyquest.assessments.api;

import java.util.List;
import java.util.UUID;

public record AssessmentQuestionResponse(
    UUID id,
    String prompt,
    int points,
    List<AssessmentOptionResponse> options
) { }
