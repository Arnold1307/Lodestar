package de.sdlc.lodestar.handoff;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReceiptParserTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void acceptsMatchingReceiptAndPreservesCanonicalJson() {
        UUID eventId = UUID.randomUUID();
        String response = """
                {"receipt":{"event_id":"%s","receiver":"SpecLab","status":"accepted",
                "received_at":"2026-12-18T08:00:00Z"}}
                """.formatted(eventId);

        ReceiptParser.ParsedReceipt parsed = ReceiptParser.parse(response, eventId, objectMapper);

        assertThat(parsed.status()).isEqualTo("accepted");
        assertThat(parsed.json()).contains("\"receiver\":\"SpecLab\"");
    }

    @Test
    void rejectsReceiptForAnotherEvent() {
        UUID eventId = UUID.randomUUID();
        String response = """
                {"receipt":{"event_id":"%s","receiver":"SpecLab","status":"accepted",
                "received_at":"2026-12-18T08:00:00Z"}}
                """.formatted(UUID.randomUUID());

        assertThatThrownBy(() -> ReceiptParser.parse(response, eventId, objectMapper))
                .isInstanceOf(InvalidReceiptException.class)
                .hasMessageContaining("does not match");
    }

    @Test
    void rejectedReceiptRequiresAReason() {
        UUID eventId = UUID.randomUUID();
        String response = """
                {"receipt":{"event_id":"%s","receiver":"SpecLab","status":"rejected",
                "received_at":"2026-12-18T08:00:00Z"}}
                """.formatted(eventId);

        assertThatThrownBy(() -> ReceiptParser.parse(response, eventId, objectMapper))
                .isInstanceOf(InvalidReceiptException.class)
                .hasMessageContaining("requires a reason");
    }

    @Test
    void rejectsUnknownReceiptFields() {
        UUID eventId = UUID.randomUUID();
        String response = """
                {"receipt":{"event_id":"%s","receiver":"SpecLab","status":"accepted",
                "received_at":"2026-12-18T08:00:00Z","unexpected":true}}
                """.formatted(eventId);

        assertThatThrownBy(() -> ReceiptParser.parse(response, eventId, objectMapper))
                .isInstanceOf(InvalidReceiptException.class)
                .hasMessageContaining("unsupported field");
    }
}
