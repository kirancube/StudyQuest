package com.studyquest.assessments.repository;

import com.studyquest.assessments.model.Assessment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssessmentRepository extends JpaRepository<Assessment, UUID> {

    @Query("select assessment from Assessment assessment where assessment.owner.id = :userId "
        + "order by assessment.createdAt desc")
    List<Assessment> findAllForUser(@Param("userId") UUID userId);

    @Query("select assessment from Assessment assessment where assessment.id = :assessmentId "
        + "and assessment.owner.id = :userId")
    Optional<Assessment> findOwned(
        @Param("assessmentId") UUID assessmentId,
        @Param("userId") UUID userId
    );
}
