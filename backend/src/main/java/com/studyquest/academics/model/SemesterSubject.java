package com.studyquest.academics.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "semester_subjects")
public class SemesterSubject {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semester_id", nullable = false)
    private Semester semester;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected SemesterSubject() {
    }

    public SemesterSubject(Semester semester, Subject subject) {
        this.id = UUID.randomUUID();
        this.semester = semester;
        this.subject = subject;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Semester getSemester() { return semester; }
    public Subject getSubject() { return subject; }
    public Instant getCreatedAt() { return createdAt; }
}
