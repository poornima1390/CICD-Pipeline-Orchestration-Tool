package com.example.worker;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mockStatic;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

/**
 * Unit tests for {@link WorkerApplication}.
 *
 * Ensures the Spring Boot application entrypoint delegates correctly
 * to {@link SpringApplication#run(Class, String...)}.
 */
class WorkerApplicationTest {

    @Test
    void testApplicationStarts() {
        // Mock SpringApplication.run() so the real Spring context is not started
        try (MockedStatic<SpringApplication> mocked =
                     mockStatic(SpringApplication.class)) {

            mocked.when(() ->
                    SpringApplication.run(WorkerApplication.class, new String[] {})
            ).thenReturn(null);

            WorkerApplication.main(new String[] {});

            // Verify the call was routed correctly
            mocked.verify(() ->
                    SpringApplication.run(WorkerApplication.class, new String[] {}));
        }
    }

    @Test
    void testWorkerApplicationClassExists() {
        // A simple sanity check that class loads properly
        WorkerApplication app = new WorkerApplication();
        assertNotNull(app);
    }
}
