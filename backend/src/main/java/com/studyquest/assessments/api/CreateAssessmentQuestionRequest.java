package com.studyquest.assessments.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateAssessmentQuestionRequest(
    @NotBlank @Size(max = 1000) String prompt,
    @NotNull @Size(min = 2, max = 6) List<@NotBlank @Size(max = 500) String> options,
    @Min(0) @Max(5) int correctOptionIndex,
    @Min(1) @Max(100) int points
) { }
