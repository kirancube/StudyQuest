package com.studyquest.academics.repository;

import com.studyquest.academics.model.AcademicYear;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AcademicYearRepository extends JpaRepository<AcademicYear, UUID> {

    @Query("select year from AcademicYear year where year.owner.id = :userId order by year.startDate desc")
    List<AcademicYear> findAllForUser(@Param("userId") UUID userId);

    @Query("select year from AcademicYear year where year.id = :yearId and year.owner.id = :userId")
    Optional<AcademicYear> findOwned(@Param("yearId") UUID yearId, @Param("userId") UUID userId);

    boolean existsByOwnerIdAndNameIgnoreCase(UUID ownerId, String name);
}
