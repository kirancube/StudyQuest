package com.studyquest.assessments.repository;

import com.studyquest.assessments.model.AttemptStatus;
import com.studyquest.assessments.model.ExamAttempt;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, UUID> {

    @Query("select attempt from ExamAttempt attempt join fetch attempt.assessment "
        + "where attempt.owner.id = :userId and attempt.status <> :inProgress "
        + "and attempt.finishedAt is not null order by attempt.finishedAt desc")
    List<ExamAttempt> findRecentResultsForUser(
        @Param("userId") UUID userId,
        @Param("inProgress") AttemptStatus inProgress,
        Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select attempt from ExamAttempt attempt join fetch attempt.assessment "
        + "where attempt.id = :attemptId and attempt.owner.id = :userId")
    Optional<ExamAttempt> findOwnedForUpdate(
        @Param("attemptId") UUID attemptId,
        @Param("userId") UUID userId
    );
}
