package de.sdlc.lodestar.handoff;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RestClientOutboxTransportTest {

    @Test
    void postsEventEnvelopeAndAcceptsOnlyMatchingReceipt() {
        UUID eventId = UUID.randomUUID();
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClientOutboxTransport transport = new RestClientOutboxTransport(
                builder,
                new ObjectMapper(),
                true,
                "https://speclab.example/api/v1/events",
                "test-token");
        server.expect(requestTo("https://speclab.example/api/v1/events"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer test-token"))
                .andExpect(header("X-SDLC-Event-Id", eventId.toString()))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {
                          "event_id":"%s",
                          "event_type":"idea.accepted",
                          "occurred_at":"2026-12-18T08:00:00Z",
                          "trace_id":"0123456789abcdef0123456789abcdef",
                          "source":{"system":"lodestar","instance":"test"},
                          "payload":{"idea_ref":"IDEA-42"}
                        }
                        """.formatted(eventId)))
                .andRespond(withSuccess("""
                        {"receipt":{"event_id":"%s","receiver":"SpecLab","status":"accepted",
                        "received_at":"2026-12-18T08:01:00Z"}}
                        """.formatted(eventId), MediaType.APPLICATION_JSON));

        DeliveryResult result = transport.send(new OutboxEvent(
                eventId, UUID.randomUUID(), "idea.accepted", "{\"idea_ref\":\"IDEA-42\"}",
                Instant.parse("2026-12-18T08:00:00Z"), "0123456789abcdef0123456789abcdef",
                "lodestar", "test", 1));

        assertThat(result.outcome()).isEqualTo(DeliveryResult.Outcome.ACCEPTED);
        assertThat(result.receiptJson()).contains(eventId.toString());
        server.verify();
    }

    @Test
    void retriesRateLimitAndRejectsMismatchedReceipt() {
        UUID eventId = UUID.randomUUID();
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        RestClientOutboxTransport transport = new RestClientOutboxTransport(
                builder, new ObjectMapper(), true, "https://speclab.example/events", "test-token");
        server.expect(requestTo("https://speclab.example/events"))
                .andRespond(org.springframework.test.web.client.response.MockRestResponseCreators.withTooManyRequests());
        DeliveryResult rateLimited = transport.send(event(eventId));
        assertThat(rateLimited.outcome()).isEqualTo(DeliveryResult.Outcome.RETRY);
        server.verify();

        RestClient.Builder mismatchBuilder = RestClient.builder();
        MockRestServiceServer mismatchServer = MockRestServiceServer.bindTo(mismatchBuilder).build();
        RestClientOutboxTransport mismatchTransport = new RestClientOutboxTransport(
                mismatchBuilder, new ObjectMapper(), true, "https://speclab.example/events", "test-token");
        mismatchServer.expect(requestTo("https://speclab.example/events"))
                .andRespond(withSuccess("""
                        {"receipt":{"event_id":"%s","receiver":"SpecLab","status":"accepted",
                        "received_at":"2026-12-18T08:01:00Z"}}
                        """.formatted(UUID.randomUUID()), MediaType.APPLICATION_JSON));

        DeliveryResult invalid = mismatchTransport.send(event(eventId));

        assertThat(invalid.outcome()).isEqualTo(DeliveryResult.Outcome.INVALID_RECEIPT);
        mismatchServer.verify();
    }

    private static OutboxEvent event(UUID eventId) {
        return new OutboxEvent(eventId, UUID.randomUUID(), "idea.accepted", "{\"idea_ref\":\"IDEA-42\"}",
                Instant.parse("2026-12-18T08:00:00Z"), "0123456789abcdef0123456789abcdef",
                "lodestar", "test", 1);
    }
}
