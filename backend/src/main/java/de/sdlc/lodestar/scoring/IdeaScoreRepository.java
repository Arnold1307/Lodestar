package de.sdlc.lodestar.scoring;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface IdeaScoreRepository extends JpaRepository<IdeaScore, UUID> {
    Optional<IdeaScore> findFirstByIdeaIdOrderByVersionDesc(UUID ideaId);
}
