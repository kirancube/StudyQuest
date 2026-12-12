package com.studyquest.academics.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CreateAcademicYearRequest(
    @NotBlank @Size(max = 80) String name,
    @NotNull LocalDate startDate,
    @NotNull LocalDate endDate
) { }
