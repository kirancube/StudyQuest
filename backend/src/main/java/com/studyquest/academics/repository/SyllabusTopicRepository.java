package com.studyquest.academics.repository;

import com.studyquest.academics.model.SyllabusTopic;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SyllabusTopicRepository extends JpaRepository<SyllabusTopic, UUID> {

    @Query("select topic from SyllabusTopic topic where topic.semesterSubject.id = :linkId "
        + "and topic.semesterSubject.semester.academicYear.owner.id = :userId order by topic.sortOrder, topic.createdAt")
    List<SyllabusTopic> findAllForSubject(@Param("linkId") UUID linkId, @Param("userId") UUID userId);

    @Query("select topic from SyllabusTopic topic where topic.id = :topicId "
        + "and topic.semesterSubject.semester.academicYear.owner.id = :userId")
    Optional<SyllabusTopic> findOwned(@Param("topicId") UUID topicId, @Param("userId") UUID userId);

    @Query("select coalesce(max(topic.sortOrder), 0) from SyllabusTopic topic where topic.semesterSubject.id = :linkId")
    int findLastSortOrder(@Param("linkId") UUID linkId);
}
