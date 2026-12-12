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
@Table(name = "calendar_events")
public class CalendarEvent {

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

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 20)
    private CalendarEventType eventType;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Column(name = "reminder_at")
    private Instant reminderAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected CalendarEvent() {
    }

    public CalendarEvent(
        UserAccount owner,
        UUID semesterSubjectId,
        String title,
        String details,
        CalendarEventType eventType,
        Instant startsAt,
        Instant endsAt,
        Instant reminderAt
    ) {
        this.id = UUID.randomUUID();
        this.owner = owner;
        this.semesterSubjectId = semesterSubjectId;
        this.title = title;
        this.details = details;
        this.eventType = eventType;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.reminderAt = reminderAt;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getSemesterSubjectId() { return semesterSubjectId; }
    public String getTitle() { return title; }
    public String getDetails() { return details; }
    public CalendarEventType getEventType() { return eventType; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public Instant getReminderAt() { return reminderAt; }
    public Instant getCreatedAt() { return createdAt; }
}
