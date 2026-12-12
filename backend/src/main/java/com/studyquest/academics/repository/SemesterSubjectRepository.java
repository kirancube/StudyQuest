package com.studyquest.academics.repository;

import com.studyquest.academics.model.SemesterSubject;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SemesterSubjectRepository extends JpaRepository<SemesterSubject, UUID> {

    @Query("select link from SemesterSubject link join fetch link.subject where link.semester.id = :semesterId "
        + "and link.semester.academicYear.owner.id = :userId order by link.subject.name")
    List<SemesterSubject> findAllForSemester(@Param("semesterId") UUID semesterId, @Param("userId") UUID userId);

    @Query("select link from SemesterSubject link join fetch link.subject where link.id = :linkId "
        + "and link.semester.academicYear.owner.id = :userId")
    Optional<SemesterSubject> findOwned(@Param("linkId") UUID linkId, @Param("userId") UUID userId);

    boolean existsBySemesterIdAndSubjectId(UUID semesterId, UUID subjectId);

    long countBySemesterId(UUID semesterId);
}
