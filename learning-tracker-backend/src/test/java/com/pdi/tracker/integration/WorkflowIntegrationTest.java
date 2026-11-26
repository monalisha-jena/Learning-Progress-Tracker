package com.pdi.tracker.integration;

import com.jayway.jsonpath.JsonPath;
import com.pdi.tracker.models.Account;
import com.pdi.tracker.repositories.AccountRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class WorkflowIntegrationTest {

    private static final String COORDINATOR_EMAIL = "coordinator@test.local";
    private static final String COORDINATOR_PASSWORD = "TestCoord#2026";
    private static final String NEW_PASSWORD = "NewPass123";

    @Autowired private WebApplicationContext context;
    @Autowired private AccountRepository accountRepository;

    private MockMvc mockMvc;

    private record Candidate(long learnerId, String email, String temporaryPassword) { }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    // ── Helpers ───────────────────────────────────────
    private static String json(String... pairs) {
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i < pairs.length; i += 2) {
            if (i > 0) sb.append(',');
            sb.append('"').append(pairs[i]).append("\":\"").append(pairs[i + 1]).append('"');
        }
        return sb.append('}').toString();
    }

    private MockHttpServletRequestBuilder loginRequest(String email, String password) {
        return post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json("email", email, "password", password));
    }

    private MockHttpServletRequestBuilder jsonPost(String url, String body, MockHttpSession session) {
        return post(url).session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private MockHttpServletRequestBuilder jsonPatch(String url, String body, MockHttpSession session) {
        return patch(url).session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private MockHttpServletRequestBuilder authGet(String url, MockHttpSession session) {
        return get(url).session(session);
    }

    private long readLong(MvcResult result, String path) throws Exception {
        Number value = JsonPath.read(result.getResponse().getContentAsString(), path);
        return value.longValue();
    }

    private String readString(MvcResult result, String path) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), path);
    }

    private MockHttpSession login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(loginRequest(email, password))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private long createActivity(MockHttpSession coordinator) throws Exception {
        MvcResult result = mockMvc.perform(jsonPost("/api/v1/activities",
                        "{\"title\":\"Activity " + UUID.randomUUID() + "\",\"topic\":\"Testing\",\"plannedHours\":2.5}",
                        coordinator))
                .andExpect(status().isCreated())
                .andReturn();
        return readLong(result, "$.id");
    }

    private Candidate createCandidate(MockHttpSession coordinator) throws Exception {
        String email = "cand-" + UUID.randomUUID() + "@example.com";
        MvcResult result = mockMvc.perform(jsonPost("/api/v1/learners",
                        json("name", "Test Candidate", "email", email, "cohort", "Test Cohort"), coordinator))
                .andExpect(status().isCreated())
                .andReturn();
        return new Candidate(readLong(result, "$.learnerId"), email, readString(result, "$.temporaryPassword"));
    }

    // ── Signs a new candidate in and completes the first-login password change ─
    private MockHttpSession activeSession(Candidate candidate) throws Exception {
        MockHttpSession session = login(candidate.email(), candidate.temporaryPassword());
        mockMvc.perform(jsonPost("/api/v1/auth/change-password",
                        json("currentPassword", candidate.temporaryPassword(), "newPassword", NEW_PASSWORD), session))
                .andExpect(status().isNoContent());
        return session;
    }

    private String assignBody(long learnerId, long activityId) {
        return "{\"learnerId\":" + learnerId + ",\"activityId\":" + activityId + "}";
    }

    // ═════════════════════════════════════════════════
    // Main workflow
    // ═════════════════════════════════════════════════
    @Test
    void mainWorkflow_createCandidate_firstLogin_assign_progress_summary() throws Exception {
        MockHttpSession coordinator = login(COORDINATOR_EMAIL, COORDINATOR_PASSWORD);
        long activityId = createActivity(coordinator);
        Candidate candidate = createCandidate(coordinator);

        // Assign, and reject the same assignment twice
        String body = assignBody(candidate.learnerId(), activityId);
        MvcResult assigned = mockMvc.perform(jsonPost("/api/v1/assignments", body, coordinator))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("Not Started"))
                .andReturn();
        long assignmentId = readLong(assigned, "$.id");
        mockMvc.perform(jsonPost("/api/v1/assignments", body, coordinator)).andExpect(status().isConflict());

        // First login: must change the temporary password before anything else
        MvcResult firstLogin = mockMvc.perform(loginRequest(candidate.email(), candidate.temporaryPassword()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("CANDIDATE"))
                .andExpect(jsonPath("$.mustChangePassword").value(true))
                .andReturn();
        MockHttpSession session = (MockHttpSession) firstLogin.getRequest().getSession(false);

        mockMvc.perform(authGet("/api/v1/me/assignments", session))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));

        mockMvc.perform(jsonPost("/api/v1/auth/change-password",
                        json("currentPassword", candidate.temporaryPassword(), "newPassword", NEW_PASSWORD), session))
                .andExpect(status().isNoContent());

        // My Training now works, and progress can be updated
        mockMvc.perform(authGet("/api/v1/me/assignments", session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("Not Started"));

        mockMvc.perform(jsonPatch("/api/v1/assignments/" + assignmentId + "/status",
                        "{\"status\":\"In Progress\"}", session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("In Progress"));

        mockMvc.perform(jsonPatch("/api/v1/assignments/" + assignmentId + "/status",
                        "{\"status\":\"Done\"}", session))
                .andExpect(status().isBadRequest());

        // Coordinator sees the same progress, and the summary endpoint responds
        mockMvc.perform(authGet("/api/v1/learners/" + candidate.learnerId() + "/assignments", coordinator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("In Progress"));

        mockMvc.perform(authGet("/api/v1/cohort-summary", coordinator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAssignments").exists());

        // Logout ends the session
        mockMvc.perform(jsonPost("/api/v1/auth/logout", "", session)).andExpect(status().isNoContent());
        mockMvc.perform(authGet("/api/v1/me/assignments", session)).andExpect(status().isUnauthorized());
    }

    // ═════════════════════════════════════════════════
    // Data rules
    // ═════════════════════════════════════════════════
    @Test
    void duplicateEmail_isRejectedWithConflict() throws Exception {
        MockHttpSession coordinator = login(COORDINATOR_EMAIL, COORDINATOR_PASSWORD);
        Candidate candidate = createCandidate(coordinator);

        mockMvc.perform(jsonPost("/api/v1/learners",
                        json("name", "Someone Else", "email", candidate.email().toUpperCase(), "cohort", "C1"),
                        coordinator))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidActivity_isRejectedWithFieldErrors() throws Exception {
        MockHttpSession coordinator = login(COORDINATOR_EMAIL, COORDINATOR_PASSWORD);

        mockMvc.perform(jsonPost("/api/v1/activities",
                        "{\"title\":\"X\",\"topic\":\"Backend\",\"plannedHours\":0}", coordinator))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.plannedHours").exists());

        mockMvc.perform(jsonPost("/api/v1/activities",
                        "{\"title\":\"\",\"topic\":\"Backend\",\"plannedHours\":4}", coordinator))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    @Test
    void unknownReferences_returnNotFound() throws Exception {
        MockHttpSession coordinator = login(COORDINATOR_EMAIL, COORDINATOR_PASSWORD);

        mockMvc.perform(jsonPost("/api/v1/assignments", assignBody(999999, 999999), coordinator))
                .andExpect(status().isNotFound());
        mockMvc.perform(jsonPatch("/api/v1/assignments/999999/status", "{\"status\":\"Completed\"}", coordinator))
                .andExpect(status().isNotFound());
    }

    // ═════════════════════════════════════════════════
    // Access control
    // ═════════════════════════════════════════════════
    @Test
    void candidate_isForbiddenFromCoordinatorEndpoints() throws Exception {
        MockHttpSession coordinator = login(COORDINATOR_EMAIL, COORDINATOR_PASSWORD);
        MockHttpSession candidate = activeSession(createCandidate(coordinator));

        mockMvc.perform(authGet("/api/v1/learners", candidate)).andExpect(status().isForbidden());
        mockMvc.perform(authGet("/api/v1/cohort-summary", candidate)).andExpect(status().isForbidden());
        mockMvc.perform(jsonPost("/api/v1/learners",
                        json("name", "N", "email", "x-" + UUID.randomUUID() + "@example.com", "cohort", "C"), candidate))
                .andExpect(status().isForbidden());
        mockMvc.perform(jsonPost("/api/v1/assignments", assignBody(1, 1), candidate))
                .andExpect(status().isForbidden());
        mockMvc.perform(jsonPost("/api/v1/activities",
                        "{\"title\":\"T\",\"topic\":\"T\",\"plannedHours\":1}", candidate))
                .andExpect(status().isForbidden());
    }

    @Test
    void candidate_cannotReadOrUpdateAnotherCandidatesAssignment() throws Exception {
        MockHttpSession coordinator = login(COORDINATOR_EMAIL, COORDINATOR_PASSWORD);
        long activityId = createActivity(coordinator);

        Candidate a = createCandidate(coordinator);
        Candidate b = createCandidate(coordinator);
        MockHttpSession sessionA = activeSession(a);
        MockHttpSession sessionB = activeSession(b);

        MvcResult assigned = mockMvc.perform(jsonPost("/api/v1/assignments",
                        assignBody(b.learnerId(), activityId), coordinator))
                .andExpect(status().isCreated())
                .andReturn();
        long assignmentId = readLong(assigned, "$.id");
        String statusUrl = "/api/v1/assignments/" + assignmentId + "/status";

        // A cannot change B's assignment, and sees none of B's training
        mockMvc.perform(jsonPatch(statusUrl, "{\"status\":\"Completed\"}", sessionA))
                .andExpect(status().isForbidden());
        mockMvc.perform(authGet("/api/v1/me/assignments", sessionA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // B can see and update their own
        mockMvc.perform(authGet("/api/v1/me/assignments", sessionB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(jsonPatch(statusUrl, "{\"status\":\"Completed\"}", sessionB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Completed"));
    }

    @Test
    void firstLogin_blocksEverythingExceptPasswordChange() throws Exception {
        MockHttpSession coordinator = login(COORDINATOR_EMAIL, COORDINATOR_PASSWORD);
        Candidate candidate = createCandidate(coordinator);
        MockHttpSession session = login(candidate.email(), candidate.temporaryPassword());

        mockMvc.perform(authGet("/api/v1/me/assignments", session))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
        mockMvc.perform(authGet("/api/v1/activities", session))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));

        mockMvc.perform(jsonPost("/api/v1/auth/change-password",
                        json("currentPassword", candidate.temporaryPassword(), "newPassword", NEW_PASSWORD), session))
                .andExpect(status().isNoContent());
        mockMvc.perform(authGet("/api/v1/activities", session)).andExpect(status().isOk());
    }

    // ═════════════════════════════════════════════════
    // Sessions and credentials
    // ═════════════════════════════════════════════════
    @Test
    void unauthenticatedAndLoggedOutRequests_return401() throws Exception {
        mockMvc.perform(get("/api/v1/activities")).andExpect(status().isUnauthorized());

        MockHttpSession coordinator = login(COORDINATOR_EMAIL, COORDINATOR_PASSWORD);
        mockMvc.perform(authGet("/api/v1/activities", coordinator)).andExpect(status().isOk());

        mockMvc.perform(jsonPost("/api/v1/auth/logout", "", coordinator)).andExpect(status().isNoContent());
        mockMvc.perform(authGet("/api/v1/activities", coordinator)).andExpect(status().isUnauthorized());
    }

    @Test
    void postWithoutCsrfToken_isRejected() throws Exception {
        MockHttpSession coordinator = login(COORDINATOR_EMAIL, COORDINATOR_PASSWORD);

        mockMvc.perform(post("/api/v1/activities")
                        .session(coordinator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"T\",\"topic\":\"T\",\"plannedHours\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidCredentials_returnGenericUnauthorized() throws Exception {
        mockMvc.perform(loginRequest(COORDINATOR_EMAIL, "wrong-password"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));

        // An unknown email gives the exact same answer, so accounts cannot be probed
        mockMvc.perform(loginRequest("nobody-" + UUID.randomUUID() + "@example.com", "whatever1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void expiredTemporaryPassword_cannotSignIn_untilCoordinatorResets() throws Exception {
        MockHttpSession coordinator = login(COORDINATOR_EMAIL, COORDINATOR_PASSWORD);
        Candidate candidate = createCandidate(coordinator);

        // Force the temporary password to be expired
        Account account = accountRepository.findByEmail(candidate.email()).orElseThrow();
        account.setTempPasswordExpiry(LocalDateTime.now().minusHours(1));
        accountRepository.save(account);

        MvcResult rejected = mockMvc.perform(loginRequest(candidate.email(), candidate.temporaryPassword()))
                .andExpect(status().isUnauthorized())
                .andReturn();
        assertTrue(rejected.getResponse().getContentAsString().toLowerCase().contains("expired"));

        // Coordinator reset issues a fresh temporary password that works
        MvcResult reset = mockMvc.perform(jsonPost("/api/v1/learners/" + candidate.learnerId() + "/reset-password",
                        "", coordinator))
                .andExpect(status().isOk())
                .andReturn();
        String newTemporary = readString(reset, "$.temporaryPassword");

        mockMvc.perform(loginRequest(candidate.email(), newTemporary))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mustChangePassword").value(true));
    }

    @Test
    void passwordReset_endsActiveSessions_andInvalidatesOldPassword() throws Exception {
        MockHttpSession coordinator = login(COORDINATOR_EMAIL, COORDINATOR_PASSWORD);
        Candidate candidate = createCandidate(coordinator);
        MockHttpSession candidateSession = login(candidate.email(), candidate.temporaryPassword());

        mockMvc.perform(jsonPost("/api/v1/learners/" + candidate.learnerId() + "/reset-password",
                        "", coordinator))
                .andExpect(status().isOk());

        // The candidate's earlier session is no longer valid
        mockMvc.perform(authGet("/api/v1/me/assignments", candidateSession))
                .andExpect(status().isUnauthorized());

        // And the old temporary password no longer works
        mockMvc.perform(loginRequest(candidate.email(), candidate.temporaryPassword()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tooManyFailedLogins_areRateLimited() throws Exception {
        String email = "ratelimit-" + UUID.randomUUID() + "@example.com";

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(loginRequest(email, "wrong-password")).andExpect(status().isUnauthorized());
        }

        mockMvc.perform(loginRequest(email, "wrong-password")).andExpect(status().isTooManyRequests());
    }
}