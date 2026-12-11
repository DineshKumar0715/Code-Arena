package com.dinesh.codearena;

import com.dinesh.codearena.entity.Role;
import com.dinesh.codearena.entity.User;
import com.dinesh.codearena.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CodeArenaIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void fullContestLifecycle_endToEnd() throws Exception {
        // 1. Seed an ADMIN and register a PARTICIPANT via API
        userRepository.save(User.builder()
                .username("admin_user")
                .email("admin@codearena.dev")
                .passwordHash(passwordEncoder.encode("secret123"))
                .role(Role.ADMIN)
                .build());

        String adminToken = loginAndGetToken("admin_user", "secret123");

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "alice_dev",
                                  "email": "alice@codearena.dev",
                                  "password": "password123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("PARTICIPANT"))
                .andReturn();
        String aliceToken = objectMapper.readTree(regResult.getResponse().getContentAsString())
                .get("accessToken").asText();

        // 2. Participant cannot create a contest (403 Forbidden)
        Instant start = Instant.now().minus(10, ChronoUnit.MINUTES);
        Instant end = Instant.now().plus(110, ChronoUnit.MINUTES);
        String contestPayload = """
                {
                  "title": "CodeArena Finals",
                  "description": "End-to-end test round",
                  "startTime": "%s",
                  "endTime": "%s",
                  "penaltyMinutes": 20
                }
                """.formatted(start.toString(), end.toString());

        mockMvc.perform(post("/api/contests")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(contestPayload))
                .andExpect(status().isForbidden());

        // 3. Admin creates live contest & adds a problem
        MvcResult contestResult = mockMvc.perform(post("/api/contests")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(contestPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("LIVE"))
                .andReturn();
        long contestId = objectMapper.readTree(contestResult.getResponse().getContentAsString())
                .get("id").asLong();

        MvcResult problemResult = mockMvc.perform(post("/api/contests/" + contestId + "/problems")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "A",
                                  "title": "Sum Two Numbers",
                                  "statement": "Return the sum of two integers.",
                                  "difficulty": "EASY",
                                  "points": 100
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long problemId = objectMapper.readTree(problemResult.getResponse().getContentAsString())
                .get("id").asLong();

        // 4. Participant registers for the contest
        mockMvc.perform(post("/api/contests/" + contestId + "/register")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isCreated());

        // 5. Participant submits WRONG_ANSWER, replays idempotency key, then submits ACCEPTED
        String waPayload = """
                {
                  "problemId": %d,
                  "language": "JAVA",
                  "sourceCode": "class Sol { int f(){ return -1; } }"
                }
                """.formatted(problemId);

        MvcResult firstSub = mockMvc.perform(post("/api/contests/" + contestId + "/submissions")
                        .header("Authorization", "Bearer " + aliceToken)
                        .header("Idempotency-Key", "idem-wa-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(waPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.verdict").value("WRONG_ANSWER"))
                .andReturn();
        long firstSubId = objectMapper.readTree(firstSub.getResponse().getContentAsString()).get("id").asLong();

        MvcResult replaySub = mockMvc.perform(post("/api/contests/" + contestId + "/submissions")
                        .header("Authorization", "Bearer " + aliceToken)
                        .header("Idempotency-Key", "idem-wa-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(waPayload))
                .andExpect(status().isCreated())
                .andReturn();
        long replaySubId = objectMapper.readTree(replaySub.getResponse().getContentAsString()).get("id").asLong();
        assertThat(replaySubId).isEqualTo(firstSubId);

        mockMvc.perform(post("/api/contests/" + contestId + "/submissions")
                        .header("Authorization", "Bearer " + aliceToken)
                        .header("Idempotency-Key", "idem-ac-2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "problemId": %d,
                                  "language": "JAVA",
                                  "sourceCode": "class Sol { public static void main(String[] a){ System.out.println(42); } }"
                                }
                                """.formatted(problemId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.verdict").value("ACCEPTED"));

        // 6. Leaderboard shows Alice ranked #1 with 100 points and >= 20 penalty minutes
        MvcResult lbResult = mockMvc.perform(get("/api/contests/" + contestId + "/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[0].username").value("alice_dev"))
                .andExpect(jsonPath("$.entries[0].rank").value(1))
                .andExpect(jsonPath("$.entries[0].totalScore").value(100))
                .andExpect(jsonPath("$.entries[0].solvedCount").value(1))
                .andReturn();

        JsonNode lbJson = objectMapper.readTree(lbResult.getResponse().getContentAsString());
        assertThat(lbJson.get("entries").get(0).get("totalPenaltyMinutes").asLong()).isGreaterThanOrEqualTo(30L);
    }

    @Test
    void submitOutsideContestWindow_returnsBadRequest() throws Exception {
        userRepository.save(User.builder()
                .username("admin_win")
                .email("admin_win@codearena.dev")
                .passwordHash(passwordEncoder.encode("secret123"))
                .role(Role.ADMIN)
                .build());
        String adminToken = loginAndGetToken("admin_win", "secret123");

        Instant futureStart = Instant.now().plus(2, ChronoUnit.HOURS);
        Instant futureEnd = Instant.now().plus(4, ChronoUnit.HOURS);

        MvcResult contestResult = mockMvc.perform(post("/api/contests")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Upcoming Round",
                                  "startTime": "%s",
                                  "endTime": "%s"
                                }
                                """.formatted(futureStart, futureEnd)))
                .andExpect(status().isCreated())
                .andReturn();
        long contestId = objectMapper.readTree(contestResult.getResponse().getContentAsString()).get("id").asLong();

        MvcResult problemResult = mockMvc.perform(post("/api/contests/" + contestId + "/problems")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "A",
                                  "title": "Warmup",
                                  "statement": "Solve it",
                                  "difficulty": "EASY",
                                  "points": 50
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long problemId = objectMapper.readTree(problemResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/contests/" + contestId + "/register")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/contests/" + contestId + "/submissions")
                        .header("Authorization", "Bearer " + adminToken)
                        .header("Idempotency-Key", "early-sub-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "problemId": %d,
                                  "language": "PYTHON",
                                  "sourceCode": "print('ACCEPTED')"
                                }
                                """.formatted(problemId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Submissions are only accepted while the contest is live"));
    }

    private String loginAndGetToken(String identifier, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usernameOrEmail": "%s",
                                  "password": "%s"
                                }
                                """.formatted(identifier, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }
}

