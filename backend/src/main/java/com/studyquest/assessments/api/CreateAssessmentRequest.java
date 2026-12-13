package com.studyquest.assessments.api;

import com.studyquest.assessments.model.AssessmentType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record CreateAssessmentRequest(
    @NotBlank @Size(max = 140) String title,
    @NotNull UUID semesterSubjectId,
    @NotNull AssessmentType type,
    @Min(1) @Max(180) int durationMinutes,
    @NotEmpty @Size(min = 2, max = 50) List<@Valid CreateAssessmentQuestionRequest> questions
) { }
