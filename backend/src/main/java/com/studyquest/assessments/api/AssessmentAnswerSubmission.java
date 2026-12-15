package com.studyquest.assessments.api;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AssessmentAnswerSubmission(
    @NotNull UUID questionId,
    UUID selectedOptionId
) { }
