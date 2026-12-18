package de.sdlc.lodestar.handoff;

@FunctionalInterface
public interface OutboxTransport {
    DeliveryResult send(OutboxEvent event);
}
