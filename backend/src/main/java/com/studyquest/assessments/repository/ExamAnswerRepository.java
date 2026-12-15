package com.studyquest.assessments.repository;

import com.studyquest.assessments.model.ExamAnswer;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExamAnswerRepository extends JpaRepository<ExamAnswer, UUID> {

    @Query("select answer from ExamAnswer answer join fetch answer.question "
        + "left join fetch answer.selectedOption where answer.attempt.id = :attemptId "
        + "order by answer.question.sortOrder")
    List<ExamAnswer> findAllForAttempt(@Param("attemptId") UUID attemptId);
}
