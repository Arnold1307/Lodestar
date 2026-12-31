package de.sdlc.lodestar.contract;

import de.sdlc.lodestar.LodestarApplication;
import de.sdlc.lodestar.decision.DecisionContract;
import de.sdlc.lodestar.decision.DecisionRequest;
import de.sdlc.lodestar.decision.DecisionResponse;
import de.sdlc.lodestar.decision.DecisionService;
import io.github.arnold1307.rulewright.test.ContractApproval;
import io.github.arnold1307.rulewright.test.ContractTest;
import io.github.arnold1307.rulewright.test.TestValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@SpringBootTest(classes = {LodestarApplication.class, DecisionContractTest.Broken.class})
class DecisionContractTest extends ContractTestData {

    @TestValueSource
    List<UUID> ideaIds() {
        // The decidable ideas appear more often, so that enough attempts reach the rules behind the error cases.
        return List.of(READY, READY, READY, READY_SCORED_TWICE, READY_SCORED_TWICE,
                WITHOUT_SCORE, WITHOUT_TARGET, PROPOSED, DEFERRED, ACCEPTED, REJECTED, UNKNOWN);
    }

    @TestValueSource
    List<String> actors() {
        return List.of("scorer-1", "portfolio owner");
    }

    @TestValueSource
    List<DecisionRequest> requests() {
        LocalDate today = LocalDate.now();
        List<DecisionRequest> requests = new ArrayList<>();
        for (String outcome : List.of("ACCEPTED", "DEFERRED", "REJECTED"))
            for (String reason : List.of("x".repeat(20), "  Fits \"our\" goals & budget.  ", "ä".repeat(2000), " " + "x".repeat(19) + " "))
                for (LocalDate date : Arrays.asList(null, today.minusDays(1), today, today.plusDays(1), today.plusYears(1)))
                    requests.add(new DecisionRequest(outcome, reason, date));
        return requests;
    }

    /** Negative example: a rejected idea never reaches the next system. */
    @TestConfiguration
    static class Broken {
        @Bean(defaultCandidate = false)
        DecisionContract forgetsRejectionEvent(DecisionService service, JdbcTemplate jdbc) {
            return new DecisionContract() {
                @Override
                public DecisionResponse decide(UUID ideaId, String actor, DecisionRequest request) {
                    DecisionResponse response = service.decide(ideaId, actor, request);
                    jdbc.update("DELETE FROM event_outbox WHERE event_type = 'idea.rejected'");
                    return response;
                }
            };
        }
    }

    @ContractApproval(DecisionContract.class)
    void contractIsApproved() {}

    @ContractTest(value = DecisionContract.class, bean = "decisionService")
    void gateKeepsContract() {}

    @ContractTest(value = DecisionContract.class, bean = "forgetsRejectionEvent", expectViolation = true)
    void contractDetectsForgottenEvent() {}
}
