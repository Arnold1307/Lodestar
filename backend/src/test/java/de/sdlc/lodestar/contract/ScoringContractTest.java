package de.sdlc.lodestar.contract;

import de.sdlc.lodestar.LodestarApplication;
import de.sdlc.lodestar.scoring.IdeaScore;
import de.sdlc.lodestar.scoring.RiceScoreRequest;
import de.sdlc.lodestar.scoring.ScoringContract;
import de.sdlc.lodestar.scoring.ScoringService;
import io.github.arnold1307.rulewright.test.ContractApproval;
import io.github.arnold1307.rulewright.test.ContractTest;
import io.github.arnold1307.rulewright.test.TestValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

@SpringBootTest(classes = {LodestarApplication.class, ScoringContractTest.Broken.class})
class ScoringContractTest extends ContractTestData {

    @TestValueSource
    List<UUID> ideaIds() {
        return List.of(READY, READY_SCORED_TWICE, WITHOUT_SCORE, PROPOSED, DEFERRED, ACCEPTED, REJECTED, WSJF, UNKNOWN);
    }

    @TestValueSource
    List<String> actors() {
        return List.of("scorer-1", "someone else");
    }

    /** Inputs the API accepts: its limits in every combination, the example from AK-7 and ordinary values. */
    @TestValueSource
    List<RiceScoreRequest> requests() {
        List<RiceScoreRequest> requests = new ArrayList<>();
        requests.add(request("300", "2", "80", "4"));
        for (String reach : List.of("0.01", "999999999999.99"))
            for (String impact : List.of("0.25", "3.00"))
                for (String confidence : List.of("50.00", "100.00"))
                    for (String effort : List.of("0.01", "999999999999.99"))
                        requests.add(request(reach, impact, confidence, effort));
        Random random = new Random(1);
        for (int i = 0; i < 200; i++)
            requests.add(new RiceScoreRequest(cents(random, 1, 1_000_000), cents(random, 25, 300),
                    cents(random, 5_000, 10_000), cents(random, 1, 10_000)));
        return requests;
    }

    private static RiceScoreRequest request(String reach, String impact, String confidence, String effort) {
        return new RiceScoreRequest(new BigDecimal(reach), new BigDecimal(impact), new BigDecimal(confidence), new BigDecimal(effort));
    }

    private static BigDecimal cents(Random random, int from, int to) {
        return BigDecimal.valueOf(random.nextInt(from, to + 1), 2);
    }

    /** Negative example: forgets that confidence is a percentage of the product. */
    @TestConfiguration
    static class Broken {
        @Bean(defaultCandidate = false)
        ScoringContract ignoresConfidence(ScoringService service) {
            return new ScoringContract() {
                @Override
                public IdeaScore scoreRice(UUID ideaId, String actor, RiceScoreRequest request) {
                    return service.scoreRice(ideaId, actor, new RiceScoreRequest(request.reach(), request.impact(),
                            new BigDecimal("100"), request.effort()));
                }
            };
        }
    }

    @ContractApproval(ScoringContract.class)
    void contractIsApproved() {}

    @ContractTest(value = ScoringContract.class, bean = "scoringService", tries = 300)
    void scoringKeepsContract() {}

    @ContractTest(value = ScoringContract.class, bean = "ignoresConfidence", expectViolation = true, tries = 300)
    void contractDetectsIgnoredConfidence() {}
}
