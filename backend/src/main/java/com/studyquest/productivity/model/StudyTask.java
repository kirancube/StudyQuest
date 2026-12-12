package com.studyquest.productivity.model;

import com.studyquest.auth.model.UserAccount;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "study_tasks")
public class StudyTask {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount owner;

    @Column(name = "semester_subject_id")
    private UUID semesterSubjectId;

    @Column(nullable = false, length = 140)
    private String title;

    @Column(length = 2000)
    private String details;

    @Column(name = "due_at", nullable = false)
    private Instant dueAt;

    @Column(name = "reminder_at")
    private Instant reminderAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TaskStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected StudyTask() {
    }

    public StudyTask(
        UserAccount owner,
        UUID semesterSubjectId,
        String title,
        String details,
        Instant dueAt,
        Instant reminderAt
    ) {
        this.id = UUID.randomUUID();
        this.owner = owner;
        this.semesterSubjectId = semesterSubjectId;
        this.title = title;
        this.details = details;
        this.dueAt = dueAt;
        this.reminderAt = reminderAt;
        this.status = TaskStatus.OPEN;
        this.createdAt = Instant.now();
    }

    public void setCompleted(boolean completed) {
        this.status = completed ? TaskStatus.COMPLETED : TaskStatus.OPEN;
        this.completedAt = completed ? Instant.now() : null;
    }

    public UUID getId() { return id; }
    public UUID getSemesterSubjectId() { return semesterSubjectId; }
    public String getTitle() { return title; }
    public String getDetails() { return details; }
    public Instant getDueAt() { return dueAt; }
    public Instant getReminderAt() { return reminderAt; }
    public TaskStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getCompletedAt() { return completedAt; }
}
