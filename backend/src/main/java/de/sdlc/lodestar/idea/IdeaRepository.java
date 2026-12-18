package de.sdlc.lodestar.idea;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IdeaRepository extends JpaRepository<Idea, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select idea from Idea idea where idea.id = :id")
    Optional<Idea> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            select idea from Idea idea
            where (:status is null or idea.status = :status)
              and (:portfolioId is null or idea.portfolioId = :portfolioId)
            order by idea.createdAt desc
            """)
    List<Idea> search(@Param("status") String status,
                      @Param("portfolioId") String portfolioId,
                      Pageable pageable);
}
