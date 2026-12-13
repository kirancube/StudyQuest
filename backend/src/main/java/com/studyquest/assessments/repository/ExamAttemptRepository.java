package com.studyquest.assessments.repository;

import com.studyquest.assessments.model.ExamAttempt;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select attempt from ExamAttempt attempt join fetch attempt.assessment "
        + "where attempt.id = :attemptId and attempt.owner.id = :userId")
    Optional<ExamAttempt> findOwnedForUpdate(
        @Param("attemptId") UUID attemptId,
        @Param("userId") UUID userId
    );
}
