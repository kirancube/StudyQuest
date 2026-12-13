package com.studyquest.assessments.repository;

import com.studyquest.assessments.model.AssessmentOption;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssessmentOptionRepository extends JpaRepository<AssessmentOption, UUID> {

    @Query("select option from AssessmentOption option where option.question.id in :questionIds "
        + "order by option.question.sortOrder, option.sortOrder")
    List<AssessmentOption> findAllForQuestions(@Param("questionIds") List<UUID> questionIds);
}
