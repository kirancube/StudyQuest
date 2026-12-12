package com.studyquest;

import com.jayway.jsonpath.JsonPath;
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

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        registry.add("studyquest.jwt.secret", () -> JWT_SECRET);
    }

    @BeforeEach
    void clearDatabase() {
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
