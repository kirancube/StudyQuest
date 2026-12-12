package com.studyquest.academics.repository;

import com.studyquest.academics.model.Material;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MaterialRepository extends JpaRepository<Material, UUID> {

    @Query("select material from Material material where material.semesterSubject.id = :linkId "
        + "and material.semesterSubject.semester.academicYear.owner.id = :userId order by material.createdAt desc")
    List<Material> findAllForSubject(@Param("linkId") UUID linkId, @Param("userId") UUID userId);
}
