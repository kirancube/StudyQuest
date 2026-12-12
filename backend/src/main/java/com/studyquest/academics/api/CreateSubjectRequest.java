package com.studyquest.academics.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateSubjectRequest(
    @NotBlank @Size(max = 100) String name,
    @Size(max = 24) String code,
    @NotBlank @Pattern(regexp = "^#[0-9a-fA-F]{6}$") String color
) { }
