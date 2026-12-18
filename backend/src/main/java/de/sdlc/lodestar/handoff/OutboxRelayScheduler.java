package de.sdlc.lodestar.handoff;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "lodestar.handoff.enabled", havingValue = "true")
public class OutboxRelayScheduler {

    private final OutboxRelay relay;

    public OutboxRelayScheduler(OutboxRelay relay) {
        this.relay = relay;
    }

    @Scheduled(fixedDelayString = "${lodestar.handoff.poll-interval:PT5S}")
    public void relayDueEvents() {
        relay.runOnce();
    }
}
