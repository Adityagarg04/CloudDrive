package com.clouddrive;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * CloudDrive Application Context Load Test.
 *
 * This is the most fundamental test in any Spring Boot project.
 *
 * WHAT IT TESTS:
 * ─────────────
 * It verifies that the entire Spring Application Context loads
 * successfully — meaning ALL beans are created, ALL configurations
 * are valid, and ALL dependency injections are wired correctly.
 *
 * WHEN IT FAILS:
 * ─────────────
 * This test fails when:
 *   • A required @Bean is missing or cannot be created
 *   • A required configuration property (e.g., DB_URL) is not provided
 *   • There is a circular dependency between beans
 *   • A class annotated with @Component, @Service, etc. has an error
 *
 * WHY @ActiveProfiles("test"):
 * ────────────────────────────
 * Activates application-test.properties, which points to an H2
 * in-memory database instead of real MySQL. This means:
 *   • No MySQL server required to run tests
 *   • Tests run in complete isolation
 *   • CI/CD pipelines (GitHub Actions) can run this without any DB setup
 *
 * This test is the safety net for Phase 2. In later phases, we will
 * add specific unit tests for each Service and Controller.
 */
@SpringBootTest
@ActiveProfiles("test")
class CloudDriveApplicationTests {

    @Test
    void contextLoads() {
        /*
         * If this method body executes without throwing an exception,
         * the entire Spring context loaded successfully.
         *
         * No assertion is needed here — the test PASSES by not FAILING.
         * This is a valid and common pattern for smoke tests in Spring Boot.
         */
    }
}
