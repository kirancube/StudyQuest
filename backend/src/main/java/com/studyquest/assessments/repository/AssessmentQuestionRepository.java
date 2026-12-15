package com.studyquest.assessments.repository;

import com.studyquest.assessments.model.AssessmentQuestion;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssessmentQuestionRepository extends JpaRepository<AssessmentQuestion, UUID> {

    List<AssessmentQuestion> findAllByAssessmentIdOrderBySortOrder(UUID assessmentId);

    int countByAssessmentId(UUID assessmentId);
}
