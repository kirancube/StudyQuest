package com.studyquest.academics.api;

import com.studyquest.academics.service.AcademicService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class AcademicController {

    private final AcademicService academics;

    public AcademicController(AcademicService academics) {
        this.academics = academics;
    }

    @GetMapping("/academic-years")
    public List<AcademicYearResponse> listYears(@AuthenticationPrincipal Jwt jwt) {
        return academics.listYears(userId(jwt));
    }

    @PostMapping("/academic-years")
    @ResponseStatus(HttpStatus.CREATED)
    public AcademicYearResponse createYear(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody CreateAcademicYearRequest request
    ) {
        return academics.createYear(userId(jwt), request);
    }

    @GetMapping("/academic-years/{yearId}/semesters")
    public List<SemesterResponse> listSemesters(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID yearId) {
        return academics.listSemesters(userId(jwt), yearId);
    }

    @PostMapping("/academic-years/{yearId}/semesters")
    @ResponseStatus(HttpStatus.CREATED)
    public SemesterResponse createSemester(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID yearId,
        @Valid @RequestBody CreateSemesterRequest request
    ) {
        return academics.createSemester(userId(jwt), yearId, request);
    }

    @GetMapping("/semesters/{semesterId}/subjects")
    public List<SubjectResponse> listSubjects(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID semesterId) {
        return academics.listSubjects(userId(jwt), semesterId);
    }

    @PostMapping("/semesters/{semesterId}/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    public SubjectResponse createSubject(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID semesterId,
        @Valid @RequestBody CreateSubjectRequest request
    ) {
        return academics.createSubject(userId(jwt), semesterId, request);
    }

    @GetMapping("/semester-subjects/{semesterSubjectId}")
    public SubjectDetailResponse getSubject(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID semesterSubjectId) {
        return academics.getSubject(userId(jwt), semesterSubjectId);
    }

    @PostMapping("/semester-subjects/{semesterSubjectId}/syllabus-topics")
    @ResponseStatus(HttpStatus.CREATED)
    public SyllabusTopicResponse createTopic(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID semesterSubjectId,
        @Valid @RequestBody CreateSyllabusTopicRequest request
    ) {
        return academics.createTopic(userId(jwt), semesterSubjectId, request);
    }

    @PutMapping("/syllabus-topics/{topicId}")
    public SyllabusTopicResponse updateTopic(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID topicId,
        @Valid @RequestBody UpdateSyllabusTopicRequest request
    ) {
        return academics.updateTopic(userId(jwt), topicId, request);
    }

    @PostMapping("/semester-subjects/{semesterSubjectId}/materials")
    @ResponseStatus(HttpStatus.CREATED)
    public MaterialResponse createMaterial(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID semesterSubjectId,
        @Valid @RequestBody CreateMaterialRequest request
    ) {
        return academics.createMaterial(userId(jwt), semesterSubjectId, request);
    }

    private UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
