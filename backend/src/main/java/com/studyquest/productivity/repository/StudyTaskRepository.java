package com.studyquest.productivity.repository;

import com.studyquest.productivity.model.StudyTask;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudyTaskRepository extends JpaRepository<StudyTask, UUID> {

    @Query("select task from StudyTask task where task.owner.id = :userId order by task.dueAt, task.createdAt desc")
    List<StudyTask> findAllForUser(@Param("userId") UUID userId);

    @Query("select task from StudyTask task where task.id = :taskId and task.owner.id = :userId")
    Optional<StudyTask> findOwned(@Param("taskId") UUID taskId, @Param("userId") UUID userId);
}
