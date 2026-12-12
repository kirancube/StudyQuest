package com.studyquest.productivity.service;

import com.studyquest.academics.api.AcademicSubjectAccess;
import com.studyquest.auth.model.UserAccount;
import com.studyquest.auth.repository.UserAccountRepository;
import com.studyquest.productivity.api.CalendarEventResponse;
import com.studyquest.productivity.api.CreateCalendarEventRequest;
import com.studyquest.productivity.api.CreateStudyTaskRequest;
import com.studyquest.productivity.api.CreateTimetableEntryRequest;
import com.studyquest.productivity.api.StudyTaskResponse;
import com.studyquest.productivity.api.TimetableEntryResponse;
import com.studyquest.productivity.api.UpdateStudyTaskRequest;
import com.studyquest.productivity.model.CalendarEvent;
import com.studyquest.productivity.model.StudyTask;
import com.studyquest.productivity.model.TimetableEntry;
import com.studyquest.productivity.repository.CalendarEventRepository;
import com.studyquest.productivity.repository.StudyTaskRepository;
import com.studyquest.productivity.repository.TimetableEntryRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductivityService {

    private final TimetableEntryRepository timetableEntries;
    private final CalendarEventRepository calendarEvents;
    private final StudyTaskRepository tasks;
    private final UserAccountRepository users;
    private final AcademicSubjectAccess academicSubjects;

    public ProductivityService(
        TimetableEntryRepository timetableEntries,
        CalendarEventRepository calendarEvents,
        StudyTaskRepository tasks,
        UserAccountRepository users,
        AcademicSubjectAccess academicSubjects
    ) {
        this.timetableEntries = timetableEntries;
        this.calendarEvents = calendarEvents;
        this.tasks = tasks;
        this.users = users;
        this.academicSubjects = academicSubjects;
    }

    @Transactional(readOnly = true)
    public List<TimetableEntryResponse> listTimetable(UUID userId, LocalDate from, LocalDate through) {
        validateTimetableQueryRange(from, through);
        return timetableEntries.findActiveForRange(userId, from, through).stream()
            .map(this::toTimetableResponse)
            .toList();
    }

    @Transactional
    public TimetableEntryResponse createTimetableEntry(UUID userId, CreateTimetableEntryRequest request) {
        if (request.activeUntil().isBefore(request.activeFrom())) {
            throw badRequest("The class end date must be on or after its start date.");
        }
        if (!request.endTime().isAfter(request.startTime())) {
            throw badRequest("Class end time must be after its start time.");
        }
        assertSubjectOwnership(userId, request.semesterSubjectId());
        if (timetableEntries.overlaps(
            userId,
            request.dayOfWeek(),
            request.activeFrom(),
            request.activeUntil(),
            request.startTime(),
            request.endTime()
        )) {
            throw badRequest("This class overlaps another timetable entry on the same day.");
        }

        return toTimetableResponse(timetableEntries.save(new TimetableEntry(
            findOwner(userId),
            request.semesterSubjectId(),
            clean(request.title()),
            cleanOptional(request.location()),
            request.dayOfWeek(),
            request.startTime(),
            request.endTime(),
            request.activeFrom(),
            request.activeUntil()
        )));
    }

    @Transactional(readOnly = true)
    public List<CalendarEventResponse> listCalendarEvents(UUID userId, Instant from, Instant to) {
        validateCalendarQueryRange(from, to);
        return calendarEvents.findOverlappingRange(userId, from, to).stream()
            .map(this::toCalendarEventResponse)
            .toList();
    }

    @Transactional
    public CalendarEventResponse createCalendarEvent(UUID userId, CreateCalendarEventRequest request) {
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw badRequest("The event end time must be after its start time.");
        }
        if (request.reminderAt() != null && request.reminderAt().isAfter(request.startsAt())) {
            throw badRequest("A reminder must be set at or before the event start time.");
        }
        assertSubjectOwnership(userId, request.semesterSubjectId());
        return toCalendarEventResponse(calendarEvents.save(new CalendarEvent(
            findOwner(userId),
            request.semesterSubjectId(),
            clean(request.title()),
            cleanOptional(request.details()),
            request.eventType(),
            request.startsAt(),
            request.endsAt(),
            request.reminderAt()
        )));
    }

    @Transactional(readOnly = true)
    public List<StudyTaskResponse> listTasks(UUID userId) {
        return tasks.findAllForUser(userId).stream().map(this::toTaskResponse).toList();
    }

    @Transactional
    public StudyTaskResponse createTask(UUID userId, CreateStudyTaskRequest request) {
        if (request.reminderAt() != null && request.reminderAt().isAfter(request.dueAt())) {
            throw badRequest("A task reminder must be set at or before its due time.");
        }
        assertSubjectOwnership(userId, request.semesterSubjectId());
        return toTaskResponse(tasks.save(new StudyTask(
            findOwner(userId),
            request.semesterSubjectId(),
            clean(request.title()),
            cleanOptional(request.details()),
            request.dueAt(),
            request.reminderAt()
        )));
    }

    @Transactional
    public StudyTaskResponse updateTask(UUID userId, UUID taskId, UpdateStudyTaskRequest request) {
        StudyTask task = tasks.findOwned(taskId, userId)
            .orElseThrow(() -> notFound("Task not found."));
        task.setCompleted(request.completed());
        return toTaskResponse(task);
    }

    private void validateTimetableQueryRange(LocalDate from, LocalDate through) {
        if (through.isBefore(from) || ChronoUnit.DAYS.between(from, through) > 31) {
            throw badRequest("The timetable date range must be ordered and no longer than 32 days.");
        }
    }

    private void validateCalendarQueryRange(Instant from, Instant to) {
        if (!to.isAfter(from) || ChronoUnit.DAYS.between(from, to) > 32) {
            throw badRequest("The calendar date range cannot exceed 32 days.");
        }
    }

    private void assertSubjectOwnership(UUID userId, UUID semesterSubjectId) {
        if (semesterSubjectId != null && !academicSubjects.isSubjectLinkOwnedBy(userId, semesterSubjectId)) {
            throw notFound("Subject not found.");
        }
    }

    private UserAccount findOwner(UUID userId) {
        return users.findById(userId)
            .orElseThrow(() -> notFound("Account not found."));
    }

    private TimetableEntryResponse toTimetableResponse(TimetableEntry entry) {
        return new TimetableEntryResponse(
            entry.getId(),
            entry.getSemesterSubjectId(),
            entry.getTitle(),
            entry.getLocation(),
            entry.getDayOfWeek(),
            entry.getStartTime(),
            entry.getEndTime(),
            entry.getActiveFrom(),
            entry.getActiveUntil(),
            entry.getCreatedAt()
        );
    }

    private CalendarEventResponse toCalendarEventResponse(CalendarEvent event) {
        return new CalendarEventResponse(
            event.getId(),
            event.getSemesterSubjectId(),
            event.getTitle(),
            event.getDetails(),
            event.getEventType(),
            event.getStartsAt(),
            event.getEndsAt(),
            event.getReminderAt(),
            event.getCreatedAt()
        );
    }

    private StudyTaskResponse toTaskResponse(StudyTask task) {
        return new StudyTaskResponse(
            task.getId(),
            task.getSemesterSubjectId(),
            task.getTitle(),
            task.getDetails(),
            task.getDueAt(),
            task.getReminderAt(),
            task.getStatus(),
            task.getCreatedAt(),
            task.getCompletedAt()
        );
    }

    private String clean(String value) {
        return value.trim();
    }

    private String cleanOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
