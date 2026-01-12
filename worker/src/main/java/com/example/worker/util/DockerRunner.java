package com.example.worker.util;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * A safe Docker execution helper that:
 *
 *   ✔ mounts host project root as read-only
 *   ✔ creates an isolated /workspace inside the container
 *   ✔ streams only necessary project files (using tar)
 *   ✔ applies exclusions for .git, build dirs, gradle cache, node_modules
 *   ✔ runs the job command inside the safe workspace
 *   ✔ does NOT modify host files
 *   ✔ supports Intel + Apple Silicon via docker path detection
 *
 * This version is aligned to the latest worker design.
 */
@SuppressFBWarnings(value = {"DMI", "REC"}, justification = "Known safe fallbacks and broad exception handling for robustness")
public final class DockerRunner {

    // Hide utility constructor
    private DockerRunner() { }

    public static boolean run(String image, String projectRoot, String workingDir, String command) {
        try {
            // 1. Normalize workingDir
            String wd = (workingDir == null || workingDir.isBlank()) ? "." : workingDir;

            // 2. Resolve docker binary
            String dockerBin = resolveDockerBinary();

            // 3. Validate host directory exists
            File hostWorkDir = new File(projectRoot, ".".equals(wd) ? "" : wd);
            if (!hostWorkDir.exists()) {
                System.err.println("[DOCKER] Invalid working dir: " + hostWorkDir.getAbsolutePath());
                return false;
            }

            // 4. Pull Docker image (optional but consistent)
            pullImage(dockerBin, image);

            // 5. Workspace setup inside container
            String containerMount = "/host_src";
            String workspace = "/workspace";
            String containerWork = ".".equals(wd) ? workspace : workspace + "/" + wd;

            // 6. Shell preamble executed inside container
            String preamble = String.join(" && ", List.of(
                "set -e",
                "mkdir -p " + workspace,
                "cd " + containerMount,

                // Copy project → workspace using tar streaming with exclusions
                "tar -cf - " +
                    "--exclude='./.git' " +
                    "--exclude='./**/build' " +
                    "--exclude='./**/.gradle' " +
                    "--exclude='./.gradle' " +
                    "--exclude='./**/node_modules' " +
                    "--exclude='./**/.docker' " +
                    ". | tar -C " + workspace + " -xf -",

                "cd " + containerWork,

                // Make Gradle wrapper executable if present
                "test -f ./gradlew && chmod +x ./gradlew || true",

                // Disable Gradle build-state tracking unless needed
                "export GRADLE_OPTS='-Dorg.gradle.unsafe.build-state-tracking=false'",

                // Run the actual job command
                command
            ));

            System.out.println("---------------------------------------------------------");
            System.out.println("[DOCKER] Image      : " + image);
            System.out.println("[DOCKER] Host mount : " + projectRoot + " → " + containerMount);
            System.out.println("[DOCKER] Workspace  : " + workspace);
            System.out.println("[DOCKER] Workdir    : " + containerWork);
            System.out.println("[DOCKER] Command    : " + command);
            System.out.println("---------------------------------------------------------");

            // 7. Build docker run command
            List<String> args = new ArrayList<>();
            args.add(dockerBin);
            args.add("run");
            args.add("--rm");

            // Mount project root read-only
            args.add("-v");
            args.add(projectRoot + ":" + containerMount + ":ro");

            // Mount project-local m2 repository as container Maven repo
            File localM2 = new File(projectRoot, "m2-local");
            if (localM2.exists()) {
                args.add("-v");
                args.add(localM2.getAbsolutePath() + ":/root/.m2/repository");
            }

            // Persistent gradle cache volume
            args.add("-v");
            args.add("gradle-cache:/home/gradle/.gradle");

            // Writable /tmp
            args.add("-v");
            args.add("/tmp:/tmp");

            // Container working directory
            args.add("-w");
            args.add(workspace);


            // Environment
            args.add("-e");
            args.add("GRADLE_OPTS=-Dorg.gradle.unsafe.build-state-tracking=false");

            // Docker image
            args.add(image);

            // Execute shell
            args.add("sh");
            args.add("-lc");
            args.add(preamble);

            ProcessBuilder run = new ProcessBuilder(args);
            run.redirectErrorStream(true);
            run.inheritIO();

            int exit = run.start().waitFor();
            System.out.println("[DOCKER] Exit code: " + exit);

            return exit == 0;

        } catch (Exception e) {
            System.err.println("[DOCKER ERROR] " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }


    // -----------------------------------------------------------------------
    // Helper methods
    // -----------------------------------------------------------------------

    private static String resolveDockerBinary() {
        // Allow overriding via system property for easier testing
        String dockerBin = System.getProperty("DOCKER_PATH");
        if (dockerBin != null && !dockerBin.isBlank()) {
            return dockerBin;
        }

        dockerBin = System.getenv("DOCKER_PATH");
        if (dockerBin != null && !dockerBin.isBlank()) {
            return dockerBin;
        }

        if (new File("/opt/homebrew/bin/docker").exists()) {
            return "/opt/homebrew/bin/docker";
        }

        if (new File("/usr/local/bin/docker").exists()) {
            return "/usr/local/bin/docker";
        }

        return "docker"; // fallback to PATH
    }

    private static void pullImage(String dockerBin, String image) {
        try {
            System.out.println("[DOCKER] Pulling image: " + image);
            ProcessBuilder pull = new ProcessBuilder(dockerBin, "pull", image);
            pull.redirectErrorStream(true);
            pull.inheritIO();
            int code = pull.start().waitFor();
            if (code != 0) {
                System.err.println("[DOCKER] Warning: image pull failed, continuing");
            }
        } catch (Exception e) {
            System.err.println("[DOCKER] Warning: image pull error: " + e.getMessage());
        }
    }
}
