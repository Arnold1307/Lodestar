package de.sdlc.lodestar.handoff;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;
@Component
public class RestClientOutboxTransport implements OutboxTransport {

    private final RestClient client;
    private final ObjectMapper objectMapper;
    private final URI endpoint;
    private final String token;

    public RestClientOutboxTransport(RestClient.Builder builder, ObjectMapper objectMapper,
                                     @Value("${lodestar.handoff.enabled:false}") boolean enabled,
                                     @Value("${lodestar.handoff.endpoint:}") String endpoint,
                                     @Value("${lodestar.handoff.token:}") String token) {
        this.objectMapper = objectMapper;
        this.client = builder.build();
        this.token = token;
        if (enabled) {
            URI configuredEndpoint;
            try {
                configuredEndpoint = URI.create(endpoint);
            } catch (IllegalArgumentException exception) {
                throw new IllegalStateException("LODESTAR_HANDOFF_URL must be an absolute HTTP(S) URL", exception);
            }
            if (!("http".equals(configuredEndpoint.getScheme()) || "https".equals(configuredEndpoint.getScheme()))
                    || configuredEndpoint.getHost() == null) {
                throw new IllegalStateException("LODESTAR_HANDOFF_URL must be an absolute HTTP(S) URL");
            }
            if (token.isBlank()) {
                throw new IllegalStateException("LODESTAR_HANDOFF_TOKEN is required when handoff is enabled");
            }
            this.endpoint = configuredEndpoint;
        } else {
            this.endpoint = null;
        }
    }

    @Override
    public DeliveryResult send(OutboxEvent event) {
        if (endpoint == null) {
            throw new IllegalStateException("Lodestar handoff relay is disabled");
        }
        try {
            JsonNode payload = objectMapper.readTree(event.payload());
            EventEnvelope envelope = new EventEnvelope(
                    event.eventId(),
                    event.eventType(),
                    event.occurredAt(),
                    event.traceId(),
                    new EventEnvelope.Source(event.sourceSystem(), event.sourceInstance()),
                    payload);
            String response = client.post()
                    .uri(endpoint)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + token)
                    .header("X-SDLC-Event-Id", event.eventId().toString())
                    .body(envelope)
                    .retrieve()
                    .body(String.class);
            return receiptResult(response, event);
        } catch (RestClientResponseException exception) {
            int status = exception.getStatusCode().value();
            if (status == 429 || status >= 500) {
                return DeliveryResult.retry("HTTP " + status);
            }
            if (exception.getResponseBodyAsString().isBlank()) {
                return DeliveryResult.rejected(null, "Permanent HTTP " + status);
            }
            try {
                ReceiptParser.ParsedReceipt receipt = ReceiptParser.parse(
                        exception.getResponseBodyAsString(), event.eventId(), objectMapper);
                if ("rejected".equals(receipt.status())) {
                    return DeliveryResult.rejected(receipt.json(), receipt.reason());
                }
            } catch (InvalidReceiptException invalidReceipt) {
                return DeliveryResult.rejected(null, "Permanent HTTP " + status
                        + " with invalid receipt: " + invalidReceipt.getMessage());
            }
            return DeliveryResult.rejected(null, "Permanent HTTP " + status);
        } catch (ResourceAccessException exception) {
            return DeliveryResult.retry("Transport error: " + exception.getClass().getSimpleName());
        } catch (InvalidReceiptException exception) {
            return DeliveryResult.invalidReceipt(exception.getMessage());
        } catch (JacksonException exception) {
            return DeliveryResult.invalidReceipt("Stored event payload is invalid JSON");
        } catch (RestClientException exception) {
            return DeliveryResult.retry("Transport error: " + exception.getClass().getSimpleName());
        }
    }

    private DeliveryResult receiptResult(String response, OutboxEvent event) {
        ReceiptParser.ParsedReceipt receipt = ReceiptParser.parse(response, event.eventId(), objectMapper);
        return switch (receipt.status()) {
            case "accepted" -> DeliveryResult.accepted(receipt.json());
            case "duplicate" -> DeliveryResult.duplicate(receipt.json());
            case "rejected" -> DeliveryResult.rejected(receipt.json(), receipt.reason());
            default -> throw new InvalidReceiptException("Receipt status is unsupported");
        };
    }
}
