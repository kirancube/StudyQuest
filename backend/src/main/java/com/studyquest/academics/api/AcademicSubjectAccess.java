package com.studyquest.academics.api;

import java.util.UUID;

public interface AcademicSubjectAccess {
    boolean isSubjectLinkOwnedBy(UUID userId, UUID semesterSubjectId);
}
