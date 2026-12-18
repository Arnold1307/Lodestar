package de.sdlc.lodestar.handoff;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/outbox")
public class OutboxController {

    private final OutboxRepository repository;

    public OutboxController(OutboxRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/dead-letters")
    @PreAuthorize("hasRole('AUDITOR')")
    public List<DeadLetterResponse> deadLetters() {
        return repository.findDeadLetters();
    }
}
