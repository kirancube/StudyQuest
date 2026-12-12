package com.studyquest;

import com.jayway.jsonpath.JsonPath;
import com.studyquest.academics.repository.AcademicYearRepository;
import com.studyquest.academics.repository.MaterialRepository;
import com.studyquest.academics.repository.SemesterRepository;
import com.studyquest.academics.repository.SemesterSubjectRepository;
import com.studyquest.academics.repository.SubjectRepository;
import com.studyquest.academics.repository.SyllabusTopicRepository;
import com.studyquest.auth.repository.UserAccountRepository;
import com.studyquest.gamification.repository.QuestRepository;
import com.studyquest.gamification.repository.XpLedgerRepository;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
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

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        registry.add("studyquest.jwt.secret", () -> JWT_SECRET);
    }

    @BeforeEach
    void clearDatabase() {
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
