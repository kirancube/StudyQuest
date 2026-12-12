package com.studyquest.academics.repository;

import com.studyquest.academics.model.Semester;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SemesterRepository extends JpaRepository<Semester, UUID> {

    @Query("select semester from Semester semester where semester.academicYear.id = :yearId "
        + "and semester.academicYear.owner.id = :userId order by semester.startDate")
    List<Semester> findAllForYear(@Param("yearId") UUID yearId, @Param("userId") UUID userId);

    @Query("select semester from Semester semester where semester.id = :semesterId "
        + "and semester.academicYear.owner.id = :userId")
    Optional<Semester> findOwned(@Param("semesterId") UUID semesterId, @Param("userId") UUID userId);

    boolean existsByAcademicYearIdAndNameIgnoreCase(UUID academicYearId, String name);

    @Query("select count(semester) > 0 from Semester semester where semester.academicYear.id = :yearId "
        + "and semester.startDate <= :endDate and semester.endDate >= :startDate")
    boolean overlaps(@Param("yearId") UUID yearId, @Param("startDate") LocalDate startDate,
                     @Param("endDate") LocalDate endDate);
}
