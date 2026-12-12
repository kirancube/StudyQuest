package com.studyquest.academics.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSyllabusTopicRequest(
    @NotBlank @Size(max = 140) String title
) { }
