package com.studyquest.assessments.model;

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
@Table(name = "assessments")
public class Assessment {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount owner;

    @Column(name = "semester_subject_id", nullable = false)
    private UUID semesterSubjectId;

    @Column(nullable = false, length = 140)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "assessment_type", nullable = false, length = 16)
    private AssessmentType type;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Assessment() {
    }

    public Assessment(
        UserAccount owner,
        UUID semesterSubjectId,
        String title,
        AssessmentType type,
        int durationMinutes
    ) {
        this.id = UUID.randomUUID();
        this.owner = owner;
        this.semesterSubjectId = semesterSubjectId;
        this.title = title;
        this.type = type;
        this.durationMinutes = durationMinutes;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getSemesterSubjectId() { return semesterSubjectId; }
    public String getTitle() { return title; }
    public AssessmentType getType() { return type; }
    public int getDurationMinutes() { return durationMinutes; }
    public Instant getCreatedAt() { return createdAt; }
}
