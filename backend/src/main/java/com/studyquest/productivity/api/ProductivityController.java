package com.studyquest.productivity.api;

import com.studyquest.productivity.service.ProductivityService;
import jakarta.validation.Valid;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ProductivityController {

    private final ProductivityService productivity;

    public ProductivityController(ProductivityService productivity) {
        this.productivity = productivity;
    }

    @GetMapping("/timetable-entries")
    public List<TimetableEntryResponse> listTimetableEntries(
        @AuthenticationPrincipal Jwt jwt,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate through
    ) {
        return productivity.listTimetable(userId(jwt), from, through);
    }

    @PostMapping("/timetable-entries")
    @ResponseStatus(HttpStatus.CREATED)
    public TimetableEntryResponse createTimetableEntry(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody CreateTimetableEntryRequest request
    ) {
        return productivity.createTimetableEntry(userId(jwt), request);
    }

    @GetMapping("/calendar-events")
    public List<CalendarEventResponse> listCalendarEvents(
        @AuthenticationPrincipal Jwt jwt,
        @RequestParam Instant from,
        @RequestParam Instant to
    ) {
        return productivity.listCalendarEvents(userId(jwt), from, to);
    }

    @PostMapping("/calendar-events")
    @ResponseStatus(HttpStatus.CREATED)
    public CalendarEventResponse createCalendarEvent(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody CreateCalendarEventRequest request
    ) {
        return productivity.createCalendarEvent(userId(jwt), request);
    }

    @GetMapping("/tasks")
    public List<StudyTaskResponse> listTasks(@AuthenticationPrincipal Jwt jwt) {
        return productivity.listTasks(userId(jwt));
    }

    @PostMapping("/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public StudyTaskResponse createTask(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody CreateStudyTaskRequest request
    ) {
        return productivity.createTask(userId(jwt), request);
    }

    @PutMapping("/tasks/{taskId}")
    public StudyTaskResponse updateTask(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID taskId,
        @Valid @RequestBody UpdateStudyTaskRequest request
    ) {
        return productivity.updateTask(userId(jwt), taskId, request);
    }

    private UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
