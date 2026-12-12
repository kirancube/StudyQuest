package com.studyquest.productivity.api;

import jakarta.validation.constraints.NotNull;

public record UpdateStudyTaskRequest(@NotNull Boolean completed) { }
