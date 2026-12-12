package com.studyquest.academics.service;

import com.studyquest.academics.api.AcademicYearResponse;
import com.studyquest.academics.api.AcademicSubjectAccess;
import com.studyquest.academics.api.CreateAcademicYearRequest;
import com.studyquest.academics.api.CreateMaterialRequest;
import com.studyquest.academics.api.CreateSemesterRequest;
import com.studyquest.academics.api.CreateSubjectRequest;
import com.studyquest.academics.api.CreateSyllabusTopicRequest;
import com.studyquest.academics.api.MaterialResponse;
import com.studyquest.academics.api.SemesterResponse;
import com.studyquest.academics.api.SubjectDetailResponse;
import com.studyquest.academics.api.SubjectResponse;
import com.studyquest.academics.api.SyllabusTopicResponse;
import com.studyquest.academics.api.UpdateSyllabusTopicRequest;
import com.studyquest.academics.model.AcademicYear;
import com.studyquest.academics.model.Material;
import com.studyquest.academics.model.Semester;
import com.studyquest.academics.model.SemesterSubject;
import com.studyquest.academics.model.Subject;
import com.studyquest.academics.model.SyllabusTopic;
import com.studyquest.academics.repository.AcademicYearRepository;
import com.studyquest.academics.repository.MaterialRepository;
import com.studyquest.academics.repository.SemesterRepository;
import com.studyquest.academics.repository.SemesterSubjectRepository;
import com.studyquest.academics.repository.SubjectRepository;
import com.studyquest.academics.repository.SyllabusTopicRepository;
import com.studyquest.auth.model.UserAccount;
import com.studyquest.auth.repository.UserAccountRepository;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AcademicService implements AcademicSubjectAccess {

    private final AcademicYearRepository years;
    private final SemesterRepository semesters;
    private final SubjectRepository subjects;
    private final SemesterSubjectRepository semesterSubjects;
    private final SyllabusTopicRepository topics;
    private final MaterialRepository materials;
    private final UserAccountRepository users;

    public AcademicService(
        AcademicYearRepository years,
        SemesterRepository semesters,
        SubjectRepository subjects,
        SemesterSubjectRepository semesterSubjects,
        SyllabusTopicRepository topics,
        MaterialRepository materials,
        UserAccountRepository users
    ) {
        this.years = years;
        this.semesters = semesters;
        this.subjects = subjects;
        this.semesterSubjects = semesterSubjects;
        this.topics = topics;
        this.materials = materials;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<AcademicYearResponse> listYears(UUID userId) {
        return years.findAllForUser(userId).stream().map(this::toYearResponse).toList();
    }

    @Transactional
    public AcademicYearResponse createYear(UUID userId, CreateAcademicYearRequest request) {
        String name = clean(request.name());
        validateDateRange(request.startDate(), request.endDate(), "Academic year");
        if (years.existsByOwnerIdAndNameIgnoreCase(userId, name)) {
            throw conflict("An academic year with that name already exists.");
        }
        UserAccount owner = users.findById(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
        return toYearResponse(years.save(new AcademicYear(owner, name, request.startDate(), request.endDate())));
    }

    @Transactional(readOnly = true)
    public List<SemesterResponse> listSemesters(UUID userId, UUID yearId) {
        if (years.findOwned(yearId, userId).isEmpty()) {
            throw notFound("Academic year not found.");
        }
        return semesters.findAllForYear(yearId, userId).stream().map(this::toSemesterResponse).toList();
    }

    @Transactional
    public SemesterResponse createSemester(UUID userId, UUID yearId, CreateSemesterRequest request) {
        AcademicYear year = years.findOwned(yearId, userId)
            .orElseThrow(() -> notFound("Academic year not found."));
        String name = clean(request.name());
        validateDateRange(request.startDate(), request.endDate(), "Semester");
        if (request.startDate().isBefore(year.getStartDate()) || request.endDate().isAfter(year.getEndDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Semester dates must fit within the academic year.");
        }
        if (semesters.existsByAcademicYearIdAndNameIgnoreCase(yearId, name)) {
            throw conflict("A semester with that name already exists in this academic year.");
        }
        if (semesters.overlaps(yearId, request.startDate(), request.endDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Semester dates cannot overlap another semester.");
        }
        return toSemesterResponse(semesters.save(
            new Semester(year, name, request.startDate(), request.endDate())
        ));
    }

    @Transactional(readOnly = true)
    public List<SubjectResponse> listSubjects(UUID userId, UUID semesterId) {
        if (semesters.findOwned(semesterId, userId).isEmpty()) {
            throw notFound("Semester not found.");
        }
        return semesterSubjects.findAllForSemester(semesterId, userId).stream()
            .map(this::toSubjectResponse)
            .toList();
    }

    @Transactional
    public SubjectResponse createSubject(UUID userId, UUID semesterId, CreateSubjectRequest request) {
        Semester semester = semesters.findOwned(semesterId, userId)
            .orElseThrow(() -> notFound("Semester not found."));
        String name = clean(request.name());
        Subject subject = subjects.findByOwnerIdAndNameIgnoreCase(userId, name).orElse(null);
        if (subject == null) {
            subject = subjects.save(new Subject(
                semester.getAcademicYear().getOwner(),
                name,
                cleanOptional(request.code()),
                request.color().trim().toUpperCase(Locale.ROOT)
            ));
        }
        if (semesterSubjects.existsBySemesterIdAndSubjectId(semesterId, subject.getId())) {
            throw conflict("That subject is already in this semester.");
        }
        return toSubjectResponse(semesterSubjects.save(new SemesterSubject(semester, subject)));
    }

    @Transactional(readOnly = true)
    public SubjectDetailResponse getSubject(UUID userId, UUID semesterSubjectId) {
        SemesterSubject link = semesterSubjects.findOwned(semesterSubjectId, userId)
            .orElseThrow(() -> notFound("Subject not found."));
        return toSubjectDetail(link, userId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isSubjectLinkOwnedBy(UUID userId, UUID semesterSubjectId) {
        return semesterSubjects.findOwned(semesterSubjectId, userId).isPresent();
    }

    @Transactional
    public SyllabusTopicResponse createTopic(UUID userId, UUID semesterSubjectId, CreateSyllabusTopicRequest request) {
        SemesterSubject link = semesterSubjects.findOwned(semesterSubjectId, userId)
            .orElseThrow(() -> notFound("Subject not found."));
        SyllabusTopic topic = new SyllabusTopic(
            link,
            clean(request.title()),
            topics.findLastSortOrder(semesterSubjectId) + 1
        );
        return toTopicResponse(topics.save(topic));
    }

    @Transactional
    public SyllabusTopicResponse updateTopic(UUID userId, UUID topicId, UpdateSyllabusTopicRequest request) {
        SyllabusTopic topic = topics.findOwned(topicId, userId)
            .orElseThrow(() -> notFound("Syllabus topic not found."));
        topic.setCompleted(request.completed());
        return toTopicResponse(topic);
    }

    @Transactional
    public MaterialResponse createMaterial(UUID userId, UUID semesterSubjectId, CreateMaterialRequest request) {
        SemesterSubject link = semesterSubjects.findOwned(semesterSubjectId, userId)
            .orElseThrow(() -> notFound("Subject not found."));
        String url = clean(request.url());
        validateResourceUrl(url);
        return toMaterialResponse(materials.save(new Material(
            link,
            clean(request.title()),
            url,
            request.resourceType()
        )));
    }

    private SubjectDetailResponse toSubjectDetail(SemesterSubject link, UUID userId) {
        Subject subject = link.getSubject();
        return new SubjectDetailResponse(
            subject.getId(),
            link.getId(),
            subject.getName(),
            subject.getCode(),
            subject.getColor(),
            topics.findAllForSubject(link.getId(), userId).stream().map(this::toTopicResponse).toList(),
            materials.findAllForSubject(link.getId(), userId).stream().map(this::toMaterialResponse).toList()
        );
    }

    private AcademicYearResponse toYearResponse(AcademicYear year) {
        return new AcademicYearResponse(year.getId(), year.getName(), year.getStartDate(), year.getEndDate(), year.getCreatedAt());
    }

    private SemesterResponse toSemesterResponse(Semester semester) {
        return new SemesterResponse(
            semester.getId(),
            semester.getAcademicYear().getId(),
            semester.getName(),
            semester.getStartDate(),
            semester.getEndDate(),
            semesterSubjects.countBySemesterId(semester.getId())
        );
    }

    private SubjectResponse toSubjectResponse(SemesterSubject link) {
        Subject subject = link.getSubject();
        return new SubjectResponse(subject.getId(), link.getId(), subject.getName(), subject.getCode(), subject.getColor());
    }

    private SyllabusTopicResponse toTopicResponse(SyllabusTopic topic) {
        return new SyllabusTopicResponse(
            topic.getId(), topic.getTitle(), topic.getSortOrder(), topic.isCompleted(), topic.getCreatedAt(), topic.getCompletedAt()
        );
    }

    private MaterialResponse toMaterialResponse(Material material) {
        return new MaterialResponse(
            material.getId(), material.getTitle(), material.getUrl(), material.getResourceType(), material.getCreatedAt()
        );
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate, String label) {
        if (!endDate.isAfter(startDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " end date must be after its start date.");
        }
    }

    private void validateResourceUrl(String value) {
        try {
            URI uri = URI.create(value);
            String scheme = uri.getScheme();
            if (uri.getHost() == null || !("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Material links must use a valid HTTP or HTTPS URL.");
        }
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

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
