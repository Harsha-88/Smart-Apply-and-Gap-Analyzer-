package com.smartapply.analyzer;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Basic "smoke test": just checks that the entire Spring application
 * context can start up without errors (all beans wire together correctly).
 * This does NOT need a real MySQL connection to pass at compile-time review,
 * but WILL need one actually running when you execute `mvn test`, since our
 * DataSource is configured for MySQL.
 */
@SpringBootTest
class SmartApplyApplicationTests {

    @Test
    void contextLoads() {
        // Intentionally empty: if the Spring context fails to start, this test fails automatically.
    }
}
