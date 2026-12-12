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
@Table(name = "syllabus_topics")
public class SyllabusTopic {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semester_subject_id", nullable = false)
    private SemesterSubject semesterSubject;

    @Column(nullable = false, length = 140)
    private String title;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private boolean completed;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected SyllabusTopic() {
    }

    public SyllabusTopic(SemesterSubject semesterSubject, String title, int sortOrder) {
        this.id = UUID.randomUUID();
        this.semesterSubject = semesterSubject;
        this.title = title;
        this.sortOrder = sortOrder;
        this.completed = false;
        this.createdAt = Instant.now();
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
        this.completedAt = completed ? Instant.now() : null;
    }

    public UUID getId() { return id; }
    public SemesterSubject getSemesterSubject() { return semesterSubject; }
    public String getTitle() { return title; }
    public int getSortOrder() { return sortOrder; }
    public boolean isCompleted() { return completed; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getCompletedAt() { return completedAt; }
}
