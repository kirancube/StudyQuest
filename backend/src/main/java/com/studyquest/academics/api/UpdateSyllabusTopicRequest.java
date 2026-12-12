package com.studyquest.academics.api;

import jakarta.validation.constraints.NotNull;

public record UpdateSyllabusTopicRequest(@NotNull Boolean completed) { }
