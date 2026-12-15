package com.studyquest.assessments.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SubmitExamAttemptRequest(
    @NotEmpty @Size(max = 50) List<@Valid AssessmentAnswerSubmission> answers
) { }
