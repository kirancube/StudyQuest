package com.studyquest;

import com.jayway.jsonpath.JsonPath;
import com.studyquest.academics.repository.AcademicYearRepository;
import com.studyquest.academics.repository.MaterialRepository;
import com.studyquest.academics.repository.SemesterRepository;
import com.studyquest.academics.repository.SemesterSubjectRepository;
import com.studyquest.academics.repository.SubjectRepository;
import com.studyquest.academics.repository.SyllabusTopicRepository;
import com.studyquest.assessments.repository.AssessmentOptionRepository;
import com.studyquest.assessments.repository.AssessmentQuestionRepository;
import com.studyquest.assessments.repository.AssessmentRepository;
import com.studyquest.assessments.repository.ExamAnswerRepository;
import com.studyquest.assessments.repository.ExamAttemptRepository;
import com.studyquest.auth.repository.UserAccountRepository;
import com.studyquest.gamification.repository.QuestRepository;
import com.studyquest.gamification.repository.XpLedgerRepository;
import com.studyquest.productivity.repository.CalendarEventRepository;
import com.studyquest.productivity.repository.StudyTaskRepository;
import com.studyquest.productivity.repository.TimetableEntryRepository;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StudyQuestApiIntegrationTest {

    private static final String JWT_SECRET = createTestSecret();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccountRepository users;

    @Autowired
    private QuestRepository quests;

    @Autowired
    private XpLedgerRepository xpLedger;

    @Autowired
    private AcademicYearRepository academicYears;

    @Autowired
    private SemesterRepository semesters;

    @Autowired
    private SubjectRepository subjects;

    @Autowired
    private SemesterSubjectRepository semesterSubjects;

    @Autowired
    private SyllabusTopicRepository syllabusTopics;

    @Autowired
    private MaterialRepository materials;

    @Autowired
    private TimetableEntryRepository timetableEntries;

    @Autowired
    private CalendarEventRepository calendarEvents;

    @Autowired
    private StudyTaskRepository tasks;

    @Autowired
    private AssessmentRepository assessments;

    @Autowired
    private AssessmentQuestionRepository assessmentQuestions;

    @Autowired
    private AssessmentOptionRepository assessmentOptions;

    @Autowired
    private ExamAttemptRepository examAttempts;

    @Autowired
    private ExamAnswerRepository examAnswers;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        registry.add("studyquest.jwt.secret", () -> JWT_SECRET);
    }

    @BeforeEach
    void clearDatabase() {
        examAnswers.deleteAllInBatch();
        examAttempts.deleteAllInBatch();
        assessmentOptions.deleteAllInBatch();
        assessmentQuestions.deleteAllInBatch();
        assessments.deleteAllInBatch();
        tasks.deleteAllInBatch();
        calendarEvents.deleteAllInBatch();
        timetableEntries.deleteAllInBatch();
        materials.deleteAllInBatch();
        syllabusTopics.deleteAllInBatch();
        semesterSubjects.deleteAllInBatch();
        subjects.deleteAllInBatch();
        semesters.deleteAllInBatch();
        academicYears.deleteAllInBatch();
        xpLedger.deleteAllInBatch();
        quests.deleteAllInBatch();
        users.deleteAllInBatch();
    }

    @Test
    void questCompletionAwardsServerOwnedXpExactlyOnce() throws Exception {
        String token = register("Rin Vale");
        String createQuestBody = """
            {"title":"Review chapter three","subject":"Biology","difficulty":"FOCUS"}
            """;

        String createdQuest = mockMvc.perform(post("/api/v1/quests")
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(createQuestBody))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.xpReward").value(25))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andReturn()
            .getResponse()
            .getContentAsString();
        String questId = JsonPath.read(createdQuest, "$.id");

        String completionBody = "{}";
        mockMvc.perform(post("/api/v1/quests/{questId}/complete", questId)
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(completionBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(post("/api/v1/quests/{questId}/complete", questId)
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(completionBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(get("/api/v1/dashboard")
                .header("Authorization", bearer(token)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalXp").value(25))
            .andExpect(jsonPath("$.level").value(1))
            .andExpect(jsonPath("$.activeQuests").value(0))
            .andExpect(jsonPath("$.completedQuests").value(1));
    }

    @Test
    void questOwnershipIsScopedToTheSignedInAccount() throws Exception {
        String ownerToken = register("Rin Vale");
        String createdQuest = mockMvc.perform(post("/api/v1/quests")
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Prepare lab notes","subject":"Chemistry","difficulty":"CHALLENGE"}
                    """))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        String questId = JsonPath.read(createdQuest, "$.id");
        String otherUserToken = register("Mira Anand");

        mockMvc.perform(post("/api/v1/quests/{questId}/complete", questId)
                .header("Authorization", bearer(otherUserToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isNotFound());
    }

    @Test
    void protectedRoutesRequireATokenAndRegistrationValidatesPasswords() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"displayName":"A","email":"invalid-email","password":"short"}
                    """))
            .andExpect(status().isBadRequest());
    }

    @Test
    void academicRecordsCreateSyllabusAndMaterialsWithinTheOwningAccount() throws Exception {
        String ownerToken = register("Rin Vale");
        String yearJson = mockMvc.perform(post("/api/v1/academic-years")
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"2026–2027","startDate":"2026-09-01","endDate":"2027-06-30"}
                    """))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        String yearId = JsonPath.read(yearJson, "$.id");

        String semesterJson = mockMvc.perform(post("/api/v1/academic-years/{yearId}/semesters", yearId)
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Fall 2026","startDate":"2026-09-01","endDate":"2026-12-20"}
                    """))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        String semesterId = JsonPath.read(semesterJson, "$.id");

        String subjectJson = mockMvc.perform(post("/api/v1/semesters/{semesterId}/subjects", semesterId)
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Calculus I","code":"MATH101","color":"#9878FF"}
                    """))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        String semesterSubjectId = JsonPath.read(subjectJson, "$.semesterSubjectId");

        String topicJson = mockMvc.perform(post(
                    "/api/v1/semester-subjects/{semesterSubjectId}/syllabus-topics", semesterSubjectId)
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Limits and continuity"}
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.sortOrder").value(1))
            .andExpect(jsonPath("$.completed").value(false))
            .andReturn()
            .getResponse()
            .getContentAsString();
        String topicId = JsonPath.read(topicJson, "$.id");

        mockMvc.perform(put("/api/v1/syllabus-topics/{topicId}", topicId)
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"completed":true}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.completed").value(true));

        mockMvc.perform(post("/api/v1/semester-subjects/{semesterSubjectId}/materials", semesterSubjectId)
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Week one slides","url":"https://example.test/slides/week-one","resourceType":"SLIDES"}
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.resourceType").value("SLIDES"));

        mockMvc.perform(get("/api/v1/semester-subjects/{semesterSubjectId}", semesterSubjectId)
                .header("Authorization", bearer(ownerToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Calculus I"))
            .andExpect(jsonPath("$.syllabusTopics[0].completed").value(true))
            .andExpect(jsonPath("$.materials[0].title").value("Week one slides"));

        String otherUserToken = register("Mira Anand");
        mockMvc.perform(get("/api/v1/academic-years/{yearId}/semesters", yearId)
                .header("Authorization", bearer(otherUserToken)))
            .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/semester-subjects/{semesterSubjectId}", semesterSubjectId)
                .header("Authorization", bearer(otherUserToken)))
            .andExpect(status().isNotFound());
    }

    @Test
    void semesterDatesMustStayWithinTheirAcademicYearAndCannotOverlap() throws Exception {
        String token = register("Rin Vale");
        String yearJson = mockMvc.perform(post("/api/v1/academic-years")
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"2026–2027","startDate":"2026-09-01","endDate":"2027-06-30"}
                    """))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        String yearId = JsonPath.read(yearJson, "$.id");

        String semester = """
            {"name":"Fall","startDate":"2026-09-01","endDate":"2026-12-20"}
            """;
        mockMvc.perform(post("/api/v1/academic-years/{yearId}/semesters", yearId)
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(semester))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/academic-years/{yearId}/semesters", yearId)
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Spring","startDate":"2026-12-01","endDate":"2027-03-30"}
                    """))
            .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/academic-years/{yearId}/semesters", yearId)
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Summer","startDate":"2027-07-01","endDate":"2027-08-15"}
                    """))
            .andExpect(status().isBadRequest());
    }

    @Test
    void timetableEventsTasksAndRemindersAreStoredForTheirOwner() throws Exception {
        String ownerToken = register("Rin Vale");
        String semesterSubjectId = createSubjectLink(ownerToken);

        String classJson = mockMvc.perform(post("/api/v1/timetable-entries")
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Lecture","location":"Room 204","semesterSubjectId":"%s",
                     "dayOfWeek":"MONDAY","startTime":"09:00","endTime":"10:30",
                     "activeFrom":"2026-09-01","activeUntil":"2027-06-30"}
                    """.formatted(semesterSubjectId)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.dayOfWeek").value("MONDAY"))
            .andExpect(jsonPath("$.semesterSubjectId").value(semesterSubjectId))
            .andReturn()
            .getResponse()
            .getContentAsString();
        String classId = JsonPath.read(classJson, "$.id");

        mockMvc.perform(get("/api/v1/timetable-entries")
                .param("from", "2026-12-07")
                .param("through", "2026-12-13")
                .header("Authorization", bearer(ownerToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(classId))
            .andExpect(jsonPath("$[0].title").value("Lecture"));

        String eventJson = mockMvc.perform(post("/api/v1/calendar-events")
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Calculus exam","details":"Bring a calculator","eventType":"EXAM",
                     "semesterSubjectId":"%s","startsAt":"2026-12-10T14:00:00Z",
                     "endsAt":"2026-12-10T15:00:00Z","reminderAt":"2026-12-10T13:30:00Z"}
                    """.formatted(semesterSubjectId)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.eventType").value("EXAM"))
            .andReturn()
            .getResponse()
            .getContentAsString();
        String eventId = JsonPath.read(eventJson, "$.id");

        mockMvc.perform(post("/api/v1/calendar-events")
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Physics exam","eventType":"EXAM","startsAt":"2026-12-16T14:00:00Z",
                     "endsAt":"2026-12-16T15:00:00Z","reminderAt":"2026-12-10T14:30:00Z"}
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/calendar-events")
                .param("from", "2026-12-10T00:00:00Z")
                .param("to", "2026-12-11T00:00:00Z")
                .header("Authorization", bearer(ownerToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(eventId))
            .andExpect(jsonPath("$[0].reminderAt").value("2026-12-10T13:30:00Z"))
            .andExpect(jsonPath("$[1].title").value("Physics exam"));

        String taskJson = mockMvc.perform(post("/api/v1/tasks")
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Review limits","details":"Finish practice set","semesterSubjectId":"%s",
                     "dueAt":"2026-12-09T18:00:00Z","reminderAt":"2026-12-09T16:00:00Z"}
                    """.formatted(semesterSubjectId)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("OPEN"))
            .andReturn()
            .getResponse()
            .getContentAsString();
        String taskId = JsonPath.read(taskJson, "$.id");

        mockMvc.perform(put("/api/v1/tasks/{taskId}", taskId)
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"completed\":true}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("COMPLETED"));
        mockMvc.perform(get("/api/v1/tasks").header("Authorization", bearer(ownerToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(taskId))
            .andExpect(jsonPath("$[0].completedAt").isNotEmpty());

        String otherUserToken = register("Mira Anand");
        mockMvc.perform(get("/api/v1/timetable-entries")
                .param("from", "2026-12-07")
                .param("through", "2026-12-13")
                .header("Authorization", bearer(otherUserToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(get("/api/v1/calendar-events")
                .param("from", "2026-12-10T00:00:00Z")
                .param("to", "2026-12-11T00:00:00Z")
                .header("Authorization", bearer(otherUserToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(put("/api/v1/tasks/{taskId}", taskId)
                .header("Authorization", bearer(otherUserToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"completed\":false}"))
            .andExpect(status().isNotFound());
    }

    @Test
    void productivityRejectsConflictingClassesAndCrossAccountSubjectLinks() throws Exception {
        String ownerToken = register("Rin Vale");
        String semesterSubjectId = createSubjectLink(ownerToken);
        mockMvc.perform(post("/api/v1/timetable-entries")
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Lecture","dayOfWeek":"MONDAY","startTime":"09:00","endTime":"10:30",
                     "activeFrom":"2026-09-01","activeUntil":"2027-06-30"}
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/timetable-entries")
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Another class","dayOfWeek":"MONDAY","startTime":"10:00","endTime":"11:00",
                     "activeFrom":"2026-09-01","activeUntil":"2027-06-30"}
                    """))
            .andExpect(status().isBadRequest());

        String otherUserToken = register("Mira Anand");
        mockMvc.perform(post("/api/v1/tasks")
                .header("Authorization", bearer(otherUserToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Private subject task","semesterSubjectId":"%s","dueAt":"2026-12-09T18:00:00Z"}
                    """.formatted(semesterSubjectId)))
            .andExpect(status().isNotFound());
    }

    @Test
    void assessmentAttemptsHideAnswerKeysAndScoreOnTheServer() throws Exception {
        String ownerToken = register("Rin Vale");
        String semesterSubjectId = createSubjectLink(ownerToken);
        String assessmentJson = mockMvc.perform(post("/api/v1/assessments")
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Limits checkpoint","semesterSubjectId":"%s","type":"QUIZ",
                     "durationMinutes":20,"questions":[
                       {"prompt":"What is 1 + 1?","options":["2","3"],"correctOptionIndex":0,"points":5},
                       {"prompt":"Which is prime?","options":["4","5","6"],"correctOptionIndex":1,"points":10}
                     ]}
                    """.formatted(semesterSubjectId)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.questions.length()").value(2))
            .andExpect(jsonPath("$.questions[0].options[0].correct").doesNotExist())
            .andReturn()
            .getResponse()
            .getContentAsString();
        String assessmentId = JsonPath.read(assessmentJson, "$.id");
        String firstQuestionId = JsonPath.read(assessmentJson, "$.questions[0].id");
        String firstCorrectOptionId = JsonPath.read(assessmentJson, "$.questions[0].options[0].id");
        String secondQuestionId = JsonPath.read(assessmentJson, "$.questions[1].id");
        String secondCorrectOptionId = JsonPath.read(assessmentJson, "$.questions[1].options[1].id");

        mockMvc.perform(get("/api/v1/assessments/{assessmentId}", assessmentId)
                .header("Authorization", bearer(ownerToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.questions[1].options[1].correct").doesNotExist())
            .andExpect(jsonPath("$.questions[1].options[1].isCorrect").doesNotExist());

        String attemptJson = mockMvc.perform(post("/api/v1/assessments/{assessmentId}/attempts", assessmentId)
                .header("Authorization", bearer(ownerToken)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.questions[0].options[0].correct").doesNotExist())
            .andReturn()
            .getResponse()
            .getContentAsString();
        String attemptId = JsonPath.read(attemptJson, "$.id");

        String otherUserToken = register("Mira Anand");
        mockMvc.perform(get("/api/v1/assessments/{assessmentId}", assessmentId)
                .header("Authorization", bearer(otherUserToken)))
            .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/exam-attempts/{attemptId}/submit", attemptId)
                .header("Authorization", bearer(otherUserToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"answers":[
                      {"questionId":"%s","selectedOptionId":"%s"},
                      {"questionId":"%s","selectedOptionId":null}
                    ]}
                    """.formatted(firstQuestionId, firstCorrectOptionId, secondQuestionId)))
            .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/exam-attempts/{attemptId}/submit", attemptId)
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"answers":[
                      {"questionId":"%s","selectedOptionId":"%s"},
                      {"questionId":"%s","selectedOptionId":"%s"}
                    ]}
                    """.formatted(firstQuestionId, secondCorrectOptionId, secondQuestionId, firstCorrectOptionId)))
            .andExpect(status().isBadRequest());

        String submission = """
            {"answers":[
              {"questionId":"%s","selectedOptionId":"%s"},
              {"questionId":"%s","selectedOptionId":null}
            ]}
            """.formatted(firstQuestionId, firstCorrectOptionId, secondQuestionId);
        mockMvc.perform(post("/api/v1/exam-attempts/{attemptId}/submit", attemptId)
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(submission))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SUBMITTED"))
            .andExpect(jsonPath("$.earnedPoints").value(5))
            .andExpect(jsonPath("$.maxPoints").value(15))
            .andExpect(jsonPath("$.scorePercent").value(33))
            .andExpect(jsonPath("$.answers[0].correct").value(true))
            .andExpect(jsonPath("$.answers[0].correctOptionText").value("2"))
            .andExpect(jsonPath("$.answers[1].correct").value(false));

        mockMvc.perform(post("/api/v1/exam-attempts/{attemptId}/submit", attemptId)
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(submission))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.earnedPoints").value(5));

        String lateAttemptJson = mockMvc.perform(post("/api/v1/assessments/{assessmentId}/attempts", assessmentId)
                .header("Authorization", bearer(ownerToken)))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        String lateAttemptId = JsonPath.read(lateAttemptJson, "$.id");
        jdbcTemplate.update(
            "UPDATE exam_attempts SET expires_at = ? WHERE id = ?",
            Timestamp.from(Instant.now().minusSeconds(1)),
            UUID.fromString(lateAttemptId)
        );
        mockMvc.perform(post("/api/v1/exam-attempts/{attemptId}/submit", lateAttemptId)
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(submission))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("TIMED_OUT"))
            .andExpect(jsonPath("$.earnedPoints").value(0))
            .andExpect(jsonPath("$.answers.length()").value(0));

        mockMvc.perform(get("/api/v1/exam-attempts")
                .header("Authorization", bearer(ownerToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].status").value("TIMED_OUT"))
            .andExpect(jsonPath("$[0].scorePercent").value(0))
            .andExpect(jsonPath("$[1].status").value("SUBMITTED"))
            .andExpect(jsonPath("$[1].assessmentType").value("QUIZ"))
            .andExpect(jsonPath("$[1].earnedPoints").value(5));

        mockMvc.perform(get("/api/v1/exam-attempts")
                .header("Authorization", bearer(otherUserToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void assessmentCreationRejectsInvalidCorrectChoiceAndForeignSubjects() throws Exception {
        String ownerToken = register("Rin Vale");
        String semesterSubjectId = createSubjectLink(ownerToken);
        String otherUserToken = register("Mira Anand");

        mockMvc.perform(post("/api/v1/assessments")
                .header("Authorization", bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Invalid quiz","semesterSubjectId":"%s","type":"QUIZ",
                     "durationMinutes":15,"questions":[
                       {"prompt":"Question one","options":["A","B"],"correctOptionIndex":3,"points":1},
                       {"prompt":"Question two","options":["A","B"],"correctOptionIndex":0,"points":1}
                     ]}
                    """.formatted(semesterSubjectId)))
            .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/assessments")
                .header("Authorization", bearer(otherUserToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Foreign quiz","semesterSubjectId":"%s","type":"QUIZ",
                     "durationMinutes":15,"questions":[
                       {"prompt":"Question one","options":["A","B"],"correctOptionIndex":0,"points":1},
                       {"prompt":"Question two","options":["A","B"],"correctOptionIndex":1,"points":1}
                     ]}
                    """.formatted(semesterSubjectId)))
            .andExpect(status().isNotFound());
    }

    private String createSubjectLink(String token) throws Exception {
        String yearJson = mockMvc.perform(post("/api/v1/academic-years")
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"2026–2027","startDate":"2026-09-01","endDate":"2027-06-30"}
                    """))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        String yearId = JsonPath.read(yearJson, "$.id");
        String semesterJson = mockMvc.perform(post("/api/v1/academic-years/{yearId}/semesters", yearId)
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Fall 2026","startDate":"2026-09-01","endDate":"2026-12-20"}
                    """))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        String semesterId = JsonPath.read(semesterJson, "$.id");
        String subjectJson = mockMvc.perform(post("/api/v1/semesters/{semesterId}/subjects", semesterId)
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Calculus I","code":"MATH101","color":"#9878FF"}
                    """))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        return JsonPath.read(subjectJson, "$.semesterSubjectId");
    }

    private String register(String displayName) throws Exception {
        String email = "student-" + UUID.randomUUID() + "@example.test";
        String password = UUID.randomUUID() + "-Q7";
        String body = """
            {"displayName":"%s","email":"%s","password":"%s"}
            """.formatted(displayName, email, password);

        String response = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
        return JsonPath.read(response, "$.accessToken");
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private static String createTestSecret() {
        byte[] secretBytes = new byte[48];
        new SecureRandom().nextBytes(secretBytes);
        return Base64.getEncoder().encodeToString(secretBytes);
    }
}
