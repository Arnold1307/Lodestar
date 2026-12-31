package de.sdlc.lodestar.intake;

import de.sdlc.lodestar.LodestarApplication;
import de.sdlc.lodestar.handoff.DeliveryResult;
import de.sdlc.lodestar.handoff.OutboxEvent;
import de.sdlc.lodestar.handoff.OutboxRelay;
import de.sdlc.lodestar.handoff.OutboxRepository;
import de.sdlc.lodestar.handoff.OutboxTransport;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.Set;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SpringBootTest(classes = LodestarApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class SubmissionControllerIntegrationTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private OutboxRepository outboxRepository;

    @BeforeEach
    void clearDatabase() {
        jdbc.update("DELETE FROM event_outbox");
        jdbc.update("DELETE FROM idea_decision");
        jdbc.update("DELETE FROM idea_score");
        jdbc.update("DELETE FROM audit_entry");
        jdbc.update("UPDATE audit_chain_head SET current_hash = NULL WHERE id = 1");
        jdbc.update("DELETE FROM submission");
        jdbc.update("DELETE FROM idea");
    }

    @Test
    void submit_isVisibleToSubmitterAndHasInitialStatus() throws Exception {
        mockMvc.perform(post("/api/v1/submissions")
                        .with(httpBasic("lodestar-test", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Stornierung ermöglichen",
                                  "problem": "Bestellungen lassen sich nach der Abgabe nicht stornieren.",
                                  "target_group": "Kundschaft",
                                  "source": "formular"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.status").value("RECEIVED"))
                .andExpect(jsonPath("$.source").value("formular"));

        mockMvc.perform(get("/api/v1/submissions/mine")
                        .with(httpBasic("lodestar-test", "test-only-password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Stornierung ermöglichen"));
    }

    @Test
    void mine_neverReturnsAnotherSubmittersSubmissions() throws Exception {
        mockMvc.perform(post("/api/v1/submissions")
                        .with(httpBasic("owner", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Private","problem":"Private submission"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/submissions/mine")
                        .with(httpBasic("other", "test-only-password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void submissionRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/submissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"No auth","problem":"Must not be accepted"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void submissionRequiresIdeaSubmitAuthority() throws Exception {
        mockMvc.perform(post("/api/v1/submissions")
                        .with(httpBasic("lodestar-po", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Wrong role","problem":"Must not be accepted"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void submissionValidatesRequiredFields() throws Exception {
        mockMvc.perform(post("/api/v1/submissions")
                        .with(httpBasic("lodestar-test", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":" ","problem":""}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void submissionRejectsUnknownSource() throws Exception {
        mockMvc.perform(post("/api/v1/submissions")
                        .with(httpBasic("lodestar-test", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Unknown source","problem":"Invalid origin","source":"bot"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void riceScoringIsVersionedAndAcceptedDecisionStaysInOutbox() throws Exception {
        UUID ideaId = createIdea();

        mockMvc.perform(put("/api/v1/ideas/" + ideaId + "/score")
                        .with(httpBasic("lodestar-po", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reach":300,"impact":2,"confidence":80,"effort":4}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.method").value("RICE"))
                .andExpect(jsonPath("$.value").value(120.0))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.scored_by").value("lodestar-po"));

        mockMvc.perform(put("/api/v1/ideas/" + ideaId + "/score")
                        .with(httpBasic("lodestar-po", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reach":300,"impact":2,"confidence":80,"effort":4}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2));

        mockMvc.perform(post("/api/v1/ideas/" + ideaId + "/decision")
                        .with(httpBasic("owner", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"outcome":"ACCEPTED","reason":"This addresses a measurable customer problem."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.scored_by").value("lodestar-po"))
                .andExpect(jsonPath("$.decided_by").value("owner"))
                .andExpect(jsonPath("$.handoff_status").value("PENDING"));

        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM event_outbox WHERE idea_id = ? AND event_type = 'idea.accepted' AND status = 'PENDING'",
                Integer.class, ideaId)).isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT payload->'score'->'inputs'->>'reach' FROM event_outbox WHERE idea_id = ? AND event_type = 'idea.accepted'",
                String.class, ideaId)).isEqualTo("300.00");
        org.assertj.core.api.Assertions.assertThat(Set.copyOf(jdbc.queryForList(
                "SELECT jsonb_object_keys(payload) FROM event_outbox WHERE idea_id = ? AND event_type = 'idea.accepted'",
                String.class, ideaId))).isEqualTo(Set.of(
                "idea_ref", "title", "problem", "target_group", "expected_outcome", "score",
                "submission_count", "decided_by", "decision_reason", "links"));
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM audit_entry WHERE action IN ('IDEA_CREATED', 'IDEA_SCORED', 'G0_DECISION')",
                Integer.class)).isGreaterThanOrEqualTo(4);

        mockMvc.perform(get("/api/v1/ideas")
                        .param("status", "ACCEPTED")
                        .param("portfolio", "default")
                        .with(httpBasic("owner", "test-only-password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/ideas/" + ideaId + "/audit")
                        .with(httpBasic("owner", "test-only-password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[3].action").value("G0_DECISION"));

        OutboxTransport acceptedTransport = mock(OutboxTransport.class);
        when(acceptedTransport.send(any())).thenAnswer(invocation -> {
            OutboxEvent event = invocation.getArgument(0);
            org.assertj.core.api.Assertions.assertThat(event.eventType()).isEqualTo("idea.accepted");
            org.assertj.core.api.Assertions.assertThat(event.traceId()).matches("[0-9a-f]{32}");
            org.assertj.core.api.Assertions.assertThat(event.sourceSystem()).isEqualTo("lodestar");
            return DeliveryResult.accepted("""
                    {"event_id":"%s","receiver":"SpecLab","status":"accepted","received_at":"2026-12-18T08:00:00Z"}
                    """.formatted(event.eventId()));
        });
        org.assertj.core.api.Assertions.assertThat(new OutboxRelay(outboxRepository, acceptedTransport).runOnce())
                .isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT handoff_status FROM idea WHERE id = ?", String.class, ideaId))
                .isEqualTo("DELIVERED");
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT status FROM event_outbox WHERE idea_id = ? AND event_type = 'idea.accepted'",
                String.class, ideaId)).isEqualTo("DELIVERED");
        mockMvc.perform(get("/api/v1/ideas/" + ideaId)
                        .with(httpBasic("owner", "test-only-password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.handoff_status").value("DELIVERED"));

        jdbc.update("UPDATE audit_entry SET action = 'TAMPERED' WHERE object_ref = "
                + "(SELECT idea_ref FROM idea WHERE id = ?) AND action = 'IDEA_CREATED'", ideaId);
        mockMvc.perform(get("/api/v1/ideas/" + ideaId + "/audit")
                        .with(httpBasic("owner", "test-only-password")))
                .andExpect(status().isInternalServerError());
    }

    @Test
    void rejectedDecisionEnqueuesContractPayload() throws Exception {
        UUID ideaId = createIdea();
        scoreIdea(ideaId);

        mockMvc.perform(post("/api/v1/ideas/" + ideaId + "/decision")
                        .with(httpBasic("owner", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"outcome":"REJECTED","reason":"This idea does not meet the current portfolio goals."}
                                """))
                .andExpect(status().isOk());

        org.assertj.core.api.Assertions.assertThat(Set.copyOf(jdbc.queryForList(
                "SELECT jsonb_object_keys(payload) FROM event_outbox WHERE idea_id = ? AND event_type = 'idea.rejected'",
                String.class, ideaId))).isEqualTo(Set.of("idea_ref", "decided_by", "decision_reason"));
    }

    @Test
    void submitterSeesDecisionAndReasonButNotWhoDecided() throws Exception {
        UUID ideaId = createIdea();
        mockMvc.perform(mineOfSubmitter())
                .andExpect(jsonPath("$[0].idea.status").value("TRIAGED"))
                .andExpect(jsonPath("$[0].idea.reason").doesNotExist());

        scoreIdea(ideaId);
        decide(ideaId, """
                {"outcome":"DEFERRED","reason":"Der Checkout wird zuerst umgebaut.","resubmit_on":"2099-01-15"}
                """);
        mockMvc.perform(mineOfSubmitter())
                .andExpect(jsonPath("$[0].idea.status").value("DEFERRED"))
                .andExpect(jsonPath("$[0].idea.resubmit_on").value("2099-01-15"));

        jdbc.update("UPDATE idea SET status = 'REJECTED' WHERE id = ?", ideaId);
        jdbc.update("""
                INSERT INTO idea_decision (id, idea_id, outcome, reason, decided_by, decided_at)
                VALUES (gen_random_uuid(), ?, 'REJECTED', 'Stornieren geht bereits im Kundenkonto.', 'owner', now())
                """, ideaId);
        mockMvc.perform(mineOfSubmitter())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].idea.idea_ref").value("IDEA-" + ideaId))
                .andExpect(jsonPath("$[0].idea.status").value("REJECTED"))
                .andExpect(jsonPath("$[0].idea.reason").value("Stornieren geht bereits im Kundenkonto."))
                .andExpect(jsonPath("$[0].idea.resubmit_on").doesNotExist())
                .andExpect(jsonPath("$[0].idea.decided_by").doesNotExist());
    }

    private static org.springframework.test.web.servlet.RequestBuilder mineOfSubmitter() {
        return get("/api/v1/submissions/mine").with(httpBasic("owner", "test-only-password"));
    }

    private void decide(UUID ideaId, String body) throws Exception {
        mockMvc.perform(post("/api/v1/ideas/" + ideaId + "/decision")
                        .with(httpBasic("owner", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());
    }

    @Test
    void transientOutboxFailureIsRescheduledAndIdeaRemainsPending() throws Exception {
        UUID ideaId = createIdea();
        scoreIdea(ideaId);
        mockMvc.perform(post("/api/v1/ideas/" + ideaId + "/decision")
                        .with(httpBasic("owner", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"outcome":"ACCEPTED","reason":"This addresses a measurable customer problem."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.handoff_status").value("PENDING"));

        OutboxTransport failingTransport = mock(OutboxTransport.class);
        when(failingTransport.send(any())).thenReturn(DeliveryResult.retry("HTTP 503"));
        org.assertj.core.api.Assertions.assertThat(new OutboxRelay(outboxRepository, failingTransport).runOnce())
                .isZero();

        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT status FROM event_outbox WHERE idea_id = ?", String.class, ideaId))
                .isEqualTo("PENDING");
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT attempt_count FROM event_outbox WHERE idea_id = ?", Integer.class, ideaId))
                .isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT handoff_status FROM idea WHERE id = ?", String.class, ideaId))
                .isEqualTo("PENDING");
    }

    @Test
    void invalidReceiptDeadLettersOutboxAndMarksHandoffFailed() throws Exception {
        UUID ideaId = createIdea();
        scoreIdea(ideaId);
        mockMvc.perform(post("/api/v1/ideas/" + ideaId + "/decision")
                        .with(httpBasic("owner", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"outcome":"ACCEPTED","reason":"This addresses a measurable customer problem."}
                                """))
                .andExpect(status().isOk());

        OutboxTransport invalidReceiptTransport = mock(OutboxTransport.class);
        when(invalidReceiptTransport.send(any()))
                .thenReturn(DeliveryResult.invalidReceipt("Receipt event_id mismatch"));
        org.assertj.core.api.Assertions.assertThat(new OutboxRelay(outboxRepository, invalidReceiptTransport).runOnce())
                .isZero();

        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT status FROM event_outbox WHERE idea_id = ?", String.class, ideaId))
                .isEqualTo("DEAD_LETTER");
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT handoff_status FROM idea WHERE id = ?", String.class, ideaId))
                .isEqualTo("FAILED");
        mockMvc.perform(get("/api/v1/outbox/dead-letters")
                        .with(httpBasic("owner", "test-only-password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].event_type").value("idea.accepted"))
                .andExpect(jsonPath("$[0].last_error").value("Receipt event_id mismatch"));
        mockMvc.perform(get("/api/v1/outbox/dead-letters")
                        .with(httpBasic("lodestar-test", "test-only-password")))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyPortfolioRoleCanMakeGateDecision() throws Exception {
        UUID ideaId = createIdea();
        scoreIdea(ideaId);

        mockMvc.perform(post("/api/v1/ideas/" + ideaId + "/decision")
                        .with(httpBasic("lodestar-po", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"outcome":"REJECTED","reason":"This is a sufficiently detailed reason."}
                                """))
                .andExpect(status().isForbidden());

        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT status FROM idea WHERE id = ?", String.class, ideaId)).isEqualTo("PRIORITIZED");
    }

    @Test
    void gateRejectsShortReasonWithoutChangingIdeaStatus() throws Exception {
        UUID ideaId = createIdea();
        scoreIdea(ideaId);

        mockMvc.perform(post("/api/v1/ideas/" + ideaId + "/decision")
                        .with(httpBasic("owner", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"outcome":"REJECTED","reason":"Too short"}
                                """))
                .andExpect(status().isBadRequest());

        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT status FROM idea WHERE id = ?", String.class, ideaId)).isEqualTo("PRIORITIZED");
    }

    @Test
    void decidedIdeaCannotBeScoredAgain() throws Exception {
        UUID ideaId = createIdea();
        scoreIdea(ideaId);
        jdbc.update("UPDATE idea SET status = 'ACCEPTED' WHERE id = ?", ideaId);
        mockMvc.perform(put("/api/v1/ideas/" + ideaId + "/score")
                        .with(httpBasic("lodestar-po", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reach":300,"impact":2,"confidence":80,"effort":4}
                                """))
                .andExpect(status().isBadRequest());
        org.assertj.core.api.Assertions.assertThat(jdbc.queryForObject(
                "SELECT status FROM idea WHERE id = ?", String.class, ideaId)).isEqualTo("ACCEPTED");
    }

    @Test
    void riceRejectsValueThatDoesNotFitIntoDatabase() throws Exception {
        UUID ideaId = createIdea();
        mockMvc.perform(put("/api/v1/ideas/" + ideaId + "/score")
                        .with(httpBasic("owner", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reach":999999999999.99,"impact":3,"confidence":100,"effort":0.01}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void riceRejectsInputsThatWouldBeRoundedByDatabase() throws Exception {
        UUID ideaId = createIdea();
        mockMvc.perform(put("/api/v1/ideas/" + ideaId + "/score")
                        .with(httpBasic("lodestar-po", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reach":300,"impact":1.234,"confidence":80,"effort":4}
                                """))
                .andExpect(status().isBadRequest());
    }

    private UUID createIdea() throws Exception {
        String submission = mockMvc.perform(post("/api/v1/submissions")
                        .with(httpBasic("owner", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Cancel orders","problem":"Customers cannot cancel orders after submission."}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID submissionId = UUID.fromString(objectMapper.readTree(submission).get("id").asText());

        String idea = mockMvc.perform(post("/api/v1/ideas")
                        .with(httpBasic("owner", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "portfolio_id":"default",
                                  "title":"Order cancellation",
                                  "problem":"Customers cannot cancel orders after submission.",
                                  "expected_metric":"Cancellation success rate",
                                  "expected_baseline":"0%",
                                  "expected_target":"80%",
                                  "submission_ids":["SUBMISSION_ID"]
                                }
                                """.replace("SUBMISSION_ID", submissionId.toString())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("TRIAGED"))
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(objectMapper.readTree(idea).get("id").asText());
    }

    private void scoreIdea(UUID ideaId) throws Exception {
        mockMvc.perform(put("/api/v1/ideas/" + ideaId + "/score")
                        .with(httpBasic("lodestar-po", "test-only-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reach":300,"impact":2,"confidence":80,"effort":4}
                                """))
                .andExpect(status().isOk());
    }
}
