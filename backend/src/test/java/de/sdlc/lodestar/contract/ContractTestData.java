package de.sdlc.lodestar.contract;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

/** Ideas in every situation the contracts distinguish. Every contract attempt is rolled back, so they stay as they are. */
@ActiveProfiles("test")
abstract class ContractTestData {

    static final UUID READY = new UUID(0, 1);
    static final UUID READY_SCORED_TWICE = new UUID(0, 2);
    static final UUID WITHOUT_SCORE = new UUID(0, 3);
    static final UUID WITHOUT_TARGET = new UUID(0, 4);
    static final UUID PROPOSED = new UUID(0, 5);
    static final UUID DEFERRED = new UUID(0, 6);
    static final UUID WSJF = new UUID(0, 7);
    static final UUID ACCEPTED = new UUID(0, 8);
    static final UUID REJECTED = new UUID(0, 9);
    static final UUID UNKNOWN = new UUID(0, 99);

    // One database for both contract tests; Testcontainers removes it when the JVM ends.
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        POSTGRES.start();
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void ideas() {
        jdbc.execute("TRUNCATE event_outbox, idea_decision, idea_score, audit_entry, submission, idea");
        jdbc.update("UPDATE audit_chain_head SET current_hash = NULL WHERE id = 1");
        jdbc.update("INSERT INTO portfolio (id, name, scoring_method) VALUES ('wsjf', 'WSJF portfolio', 'WSJF') ON CONFLICT DO NOTHING");
        idea(READY, "default", "PRIORITIZED", "5 %", 1);
        idea(READY_SCORED_TWICE, "default", "PRIORITIZED", "5 %", 2);
        idea(WITHOUT_SCORE, "default", "PRIORITIZED", "5 %", 0);
        idea(WITHOUT_TARGET, "default", "PRIORITIZED", " ", 1);
        idea(PROPOSED, "default", "PROPOSED", "5 %", 0);
        idea(DEFERRED, "default", "DEFERRED", "5 %", 1);
        idea(ACCEPTED, "default", "ACCEPTED", "5 %", 1);
        idea(REJECTED, "default", "REJECTED", "5 %", 1);
        idea(WSJF, "wsjf", "PROPOSED", "5 %", 0);
    }

    private void idea(UUID id, String portfolio, String status, String target, int scores) {
        jdbc.update("""
                INSERT INTO idea (id, idea_ref, portfolio_id, title, problem, expected_metric, expected_baseline,
                                  expected_target, status, created_by, created_at)
                VALUES (?, ?, ?, 'Cancel orders', 'Orders cannot be cancelled', 'Support tickets', '20 %', ?, ?, 'submitter', now())
                """, id, "IDEA-" + id.getLeastSignificantBits(), portfolio, target, status);
        for (int version = 1; version <= scores; version++) {
            jdbc.update("""
                    INSERT INTO idea_score (id, idea_id, method, reach, impact, confidence, effort, value, scored_by, scored_at, version)
                    VALUES (gen_random_uuid(), ?, 'RICE', 300, 2, 80, 4, 120, ?, now(), ?)
                    """, id, "scorer-" + version, version);
        }
    }
}
