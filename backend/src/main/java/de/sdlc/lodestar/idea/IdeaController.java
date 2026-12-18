package de.sdlc.lodestar.idea;

import de.sdlc.lodestar.audit.AuditEntryResponse;
import de.sdlc.lodestar.audit.AuditReader;
import de.sdlc.lodestar.decision.DecisionRequest;
import de.sdlc.lodestar.decision.DecisionResponse;
import de.sdlc.lodestar.decision.DecisionService;
import de.sdlc.lodestar.scoring.RiceScoreRequest;
import de.sdlc.lodestar.scoring.ScoreResponse;
import de.sdlc.lodestar.scoring.ScoringService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;
import java.util.List;

@RestController
@RequestMapping("/api/v1/ideas")
public class IdeaController {

    private final IdeaService ideas;
    private final ScoringService scoring;
    private final DecisionService decisions;
    private final AuditReader audit;

    public IdeaController(IdeaService ideas, ScoringService scoring, DecisionService decisions,
                          AuditReader audit) {
        this.ideas = ideas;
        this.scoring = scoring;
        this.decisions = decisions;
        this.audit = audit;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('PO', 'PORTFOLIO', 'AUDITOR')")
    public List<IdeaResponse> search(@RequestParam(required = false) String status,
                                     @RequestParam(required = false, name = "portfolio") String portfolioId) {
        return ideas.search(status, portfolioId).stream().map(IdeaResponse::from).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('PO', 'PORTFOLIO', 'AUDITOR')")
    public IdeaResponse find(@PathVariable UUID id) {
        return IdeaResponse.from(ideas.find(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('PO')")
    public ResponseEntity<IdeaResponse> create(Authentication authentication,
                                                @Valid @RequestBody CreateIdeaRequest request) {
        return ResponseEntity.status(201)
                .body(IdeaResponse.from(ideas.create(authentication.getName(), request)));
    }

    @PutMapping("/{id}/score")
    @PreAuthorize("hasRole('PO')")
    public ScoreResponse score(Authentication authentication, @PathVariable UUID id,
                               @Valid @RequestBody RiceScoreRequest request) {
        return ScoreResponse.from(scoring.scoreRice(id, authentication.getName(), request));
    }

    @PostMapping("/{id}/decision")
    @PreAuthorize("hasRole('PORTFOLIO')")
    public DecisionResponse decide(Authentication authentication, @PathVariable UUID id,
                                  @Valid @RequestBody DecisionRequest request) {
        return decisions.decide(id, authentication.getName(), request);
    }

    @GetMapping("/{id}/audit")
    @PreAuthorize("hasRole('AUDITOR')")
    public List<AuditEntryResponse> audit(@PathVariable UUID id) {
        Idea idea = ideas.find(id);
        return audit.forObject(idea.getIdeaRef());
    }
}
