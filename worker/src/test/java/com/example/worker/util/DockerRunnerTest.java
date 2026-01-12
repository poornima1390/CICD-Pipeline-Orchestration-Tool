package com.example.worker.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
// FileWriter replaced with Files.newBufferedWriter (explicit UTF-8)
import java.nio.file.Files;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link DockerRunner}.
 *
 * These tests:
 *   ✔ Avoid running real Docker
 *   ✔ Use temporary fake docker binaries
 *   ✔ Cover error-handling, early exits, and success paths
 */
class DockerRunnerTest {

    @Test
    void runShouldReturnFalseWhenWorkingDirMissing() {
        File temp = new File("nonexistent-" + System.nanoTime());
        assertFalse(
                DockerRunner.run(
                        "gradle:jdk17",
                        temp.getAbsolutePath(),
                        "build",
                        "./gradlew build"
                )
        );
    }

    @Test
    void runShouldReturnFalseWhenProcessThrowsException() {
        // Fake DOCKER_PATH pointing to something invalid → triggers catch in run()
        try {
            setEnv("DOCKER_PATH", "/nonexistent/path/to/docker");

            File project = Files.createTempDirectory("proj").toFile();

            boolean result = DockerRunner.run(
                    "gradle:jdk17",
                    project.getAbsolutePath(),
                    ".",
                    "./gradlew build"
            );

            assertFalse(result);

        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void runShouldSucceedWithFakeDockerReturningZero() {
        try {
            // Create fake docker that always exits 0
            File fake = Files.createTempFile("fake-docker", "").toFile();
            try (java.io.BufferedWriter fw = java.nio.file.Files.newBufferedWriter(fake.toPath(), java.nio.charset.StandardCharsets.UTF_8)) {
                fw.write("#!/bin/sh\nexit 0\n");
            }
            fake.setExecutable(true);

            // Use DOCKER_PATH override
            setEnv("DOCKER_PATH", fake.getAbsolutePath());

            File project = Files.createTempDirectory("proj").toFile();
            java.nio.file.Files.createDirectories(project.toPath().resolve("src")); // working dir exists

            boolean result = DockerRunner.run(
                    "gradle:jdk17",
                    project.getAbsolutePath(),
                    ".",
                    "echo hello"
            );

            assertTrue(result);

        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void resolveDockerBinaryShouldUseEnvironmentVariable() throws Exception {
        File fake = Files.createTempFile("fake-docker-bin", "").toFile();
        try (java.io.BufferedWriter bw = java.nio.file.Files.newBufferedWriter(fake.toPath(), java.nio.charset.StandardCharsets.UTF_8)) {
            bw.write("#!/bin/sh\nexit 0\n");
        }
        fake.setExecutable(true);

        setEnv("DOCKER_PATH", fake.getAbsolutePath());

        // indirect call via run() ensures resolveDockerBinary() uses env var
        File project = Files.createTempDirectory("proj").toFile();
        java.nio.file.Files.createDirectories(project.toPath().resolve("wd"));
        boolean result = DockerRunner.run(
                "gradle:jdk17",
                project.getAbsolutePath(),
                "wd",
                "echo hi"
        );

        // if it reaches the fake binary, run() succeeds
        assertTrue(result);
    }

    /**
     * Minimal environment variable setter.
     * Private so SpotBugs does not warn about reflective public API.
     */
    private void setEnv(String key, String value) throws Exception {
        // For tests we prefer setting a system property which DockerRunner now honors.
        System.setProperty(key, value);
    }
}
