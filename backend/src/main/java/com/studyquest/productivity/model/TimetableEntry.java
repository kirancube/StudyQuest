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
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "timetable_entries")
public class TimetableEntry {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount owner;

    @Column(name = "semester_subject_id")
    private UUID semesterSubjectId;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(length = 120)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 9)
    private DayOfWeek dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "active_from", nullable = false)
    private LocalDate activeFrom;

    @Column(name = "active_until", nullable = false)
    private LocalDate activeUntil;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected TimetableEntry() {
    }

    public TimetableEntry(
        UserAccount owner,
        UUID semesterSubjectId,
        String title,
        String location,
        DayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        LocalDate activeFrom,
        LocalDate activeUntil
    ) {
        this.id = UUID.randomUUID();
        this.owner = owner;
        this.semesterSubjectId = semesterSubjectId;
        this.title = title;
        this.location = location;
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.activeFrom = activeFrom;
        this.activeUntil = activeUntil;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getSemesterSubjectId() { return semesterSubjectId; }
    public String getTitle() { return title; }
    public String getLocation() { return location; }
    public DayOfWeek getDayOfWeek() { return dayOfWeek; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public LocalDate getActiveFrom() { return activeFrom; }
    public LocalDate getActiveUntil() { return activeUntil; }
    public Instant getCreatedAt() { return createdAt; }
}
