package de.sdlc.lodestar.intake;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class SubmissionService {

    private final SubmissionRepository repository;

    public SubmissionService(SubmissionRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Submission create(String authorId, CreateSubmissionRequest request) {
        SubmissionSource source = SubmissionSource.parse(request.source());
        return repository.save(new Submission(
                UUID.randomUUID(),
                request.title().trim(),
                request.problem().trim(),
                blankToNull(request.targetGroup()),
                source,
                authorId,
                Instant.now()));
    }

    @Transactional(readOnly = true)
    public List<Submission> findMine(String authorId) {
        return repository.findByAuthorIdOrderByCreatedAtDesc(authorId);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
