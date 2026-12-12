package com.studyquest.academics.repository;

import com.studyquest.academics.model.Subject;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubjectRepository extends JpaRepository<Subject, UUID> {
    Optional<Subject> findByOwnerIdAndNameIgnoreCase(UUID ownerId, String name);
}
