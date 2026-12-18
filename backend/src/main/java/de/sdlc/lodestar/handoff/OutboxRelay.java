package de.sdlc.lodestar.handoff;

import org.springframework.stereotype.Service;

@Service
public class OutboxRelay {

    private final OutboxRepository repository;
    private final OutboxTransport transport;

    public OutboxRelay(OutboxRepository repository, OutboxTransport transport) {
        this.repository = repository;
        this.transport = transport;
    }

    public int runOnce() {
        int delivered = 0;
        for (OutboxEvent event : repository.claimDue()) {
            DeliveryResult result = transport.send(event);
            switch (result.outcome()) {
                case ACCEPTED, DUPLICATE -> {
                    if (repository.markDelivered(event, result.receiptJson())) {
                        delivered++;
                    }
                }
                case REJECTED, INVALID_RECEIPT ->
                        repository.markDeadLetter(event, result.receiptJson(), result.detail());
                case RETRY -> repository.reschedule(event, result.detail());
            }
        }
        return delivered;
    }
}
