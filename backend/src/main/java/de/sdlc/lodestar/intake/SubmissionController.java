package de.sdlc.lodestar.intake;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/submissions")
public class SubmissionController {

    private final SubmissionService service;

    public SubmissionController(SubmissionService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('idea.submit')")
    public ResponseEntity<SubmissionResponse> create(
            Authentication authentication,
            @Valid @RequestBody CreateSubmissionRequest request) {
        Submission submission = service.create(authentication.getName(), request);
        return ResponseEntity.created(URI.create("/api/v1/submissions/" + submission.getId()))
                .body(SubmissionResponse.from(submission));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAuthority('idea.submit')")
    public List<SubmissionResponse> mine(Authentication authentication) {
        return service.findMine(authentication.getName()).stream()
                .map(SubmissionResponse::from)
                .toList();
    }
}
