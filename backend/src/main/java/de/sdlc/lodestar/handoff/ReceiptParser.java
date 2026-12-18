package de.sdlc.lodestar.handoff;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Set;
import java.util.UUID;

final class ReceiptParser {

    private static final Set<String> FIELDS = Set.of("event_id", "receiver", "status", "reason", "received_at");

    private ReceiptParser() {}

    static ParsedReceipt parse(String body, UUID expectedEventId, ObjectMapper mapper) {
        try {
            JsonNode root = mapper.readTree(body);
            JsonNode receipt = root == null ? null : root.get("receipt");
            if (receipt == null || !receipt.isObject()) {
                throw new InvalidReceiptException("Response has no receipt object");
            }
            for (String field : receipt.propertyNames()) {
                if (!FIELDS.contains(field)) {
                    throw new InvalidReceiptException("Receipt contains an unsupported field");
                }
            }

            UUID eventId = UUID.fromString(requiredText(receipt, "event_id"));
            if (!expectedEventId.equals(eventId)) {
                throw new InvalidReceiptException("Receipt event_id does not match the delivered event");
            }
            String receiver = requiredText(receipt, "receiver");
            if (receiver.isBlank()) {
                throw new InvalidReceiptException("Receipt receiver must not be blank");
            }
            String status = requiredText(receipt, "status");
            if (!Set.of("accepted", "duplicate", "rejected").contains(status)) {
                throw new InvalidReceiptException("Receipt status is unsupported");
            }
            Instant.parse(requiredText(receipt, "received_at"));
            String reason = optionalText(receipt, "reason");
            if ("rejected".equals(status) && (reason == null || reason.isBlank())) {
                throw new InvalidReceiptException("Rejected receipt requires a reason");
            }
            String serialized = mapper.writeValueAsString(receipt);
            return new ParsedReceipt(status, serialized,
                    "rejected".equals(status) ? reason : null);
        } catch (InvalidReceiptException exception) {
            throw exception;
        } catch (JacksonException | DateTimeParseException | IllegalArgumentException exception) {
            throw new InvalidReceiptException("Receipt is malformed", exception);
        }
    }

    private static String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isString()) {
            throw new InvalidReceiptException("Receipt field " + field + " is required");
        }
        return value.asString();
    }

    private static String optionalText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null) {
            return null;
        }
        if (!value.isString()) {
            throw new InvalidReceiptException("Receipt field " + field + " must be a string");
        }
        return value.asString();
    }

    record ParsedReceipt(String status, String json, String reason) {}
}
