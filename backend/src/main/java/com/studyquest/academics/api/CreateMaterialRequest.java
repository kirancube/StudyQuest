package com.studyquest.academics.api;

import com.studyquest.academics.model.ResourceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateMaterialRequest(
    @NotBlank @Size(max = 140) String title,
    @NotBlank @Size(max = 2048) String url,
    @NotNull ResourceType resourceType
) { }
