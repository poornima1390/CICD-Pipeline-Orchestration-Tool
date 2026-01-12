package com.example.cicd.commands;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;

/**
 * Executes a CI/CD pipeline through the remote server.
 * This command validates local Git state before dispatching
 * the request as required by the specification.
 *
 * Rules:
 * 1) Exactly one of --name or --file must be passed.
 * 2) If --branch is provided, it must match the currently checked-out Git branch.
 * 3) If --branch is NOT provided, the effective branch = "main",
 *    and the CLI verifies that the local branch is "main".
 * 4) If --commit is provided, it must match the current commit hash.
 * 5) If --commit is NOT provided, the effective commit = current HEAD commit.
 * 6) The effective branch/commit values are sent to the server.
 */
@Command(name = "run", description = "Execute a CI/CD pipeline remotely.")
public class RunCommand implements Runnable {

    @Option(names = "--name", description = "Pipeline name", required = false)
    private String name;

    @Option(names = "--file", description = "Pipeline YAML file path", required = false)
    private String file;

    @Option(names = "--branch", description = "Git branch to validate against", required = false)
    private String branch;   // raw user input (may be null)

    @Option(names = "--commit", description = "Git commit hash to validate against", required = false)
    private String commit;   // raw user input (may be null)

    private static String SERVER_URL = "http://localhost:8080/api/run";
    private static final MediaType JSON = MediaType.parse("application/json");

    // Package-private for tests to override the server URL (uses same format as default)
    static void setServerUrl(String url) {
        SERVER_URL = url;
    }

    @Override
    public void run() {
        if (!validateExclusiveFlags()) {
            return;
        }

        // 1. Resolve local Git state
        String localBranch = resolveLocalBranch();
        String localCommit = resolveLocalCommit();

        // 2. Compute EFFECTIVE branch/commit according to the spec
        //    - default branch = "main" when --branch is not provided
        //    - default commit = local HEAD when --commit is not provided
        String effectiveBranch =
                (branch != null && !branch.isBlank()) ? branch : "main";
        String effectiveCommit =
                (commit != null && !commit.isBlank()) ? commit : localCommit;

        // 3. Validate Git state against these effective values
        if (!validateGitState(localBranch, localCommit, effectiveBranch, effectiveCommit)) {
            return;
        }

        // 4. Read pipeline YAML (for --file mode)
        String pipelineYaml = "";
        if (file != null) {
            try {
                pipelineYaml = java.nio.file.Files.readString(
                        java.nio.file.Paths.get(file),
                        java.nio.charset.StandardCharsets.UTF_8);
            } catch (IOException e) {
                System.err.println("Failed to read pipeline file: " + e.getMessage());
                return;
            }
        }

        // Prepare YAML as a JSON string value (properly quoted/escaped)
        String pipelineYamlJson;
        try {
            pipelineYamlJson = new ObjectMapper().writeValueAsString(pipelineYaml);
        } catch (Exception e) {
            System.err.println("Failed to serialize pipeline YAML: " + e.getMessage());
            return;
        }

        // 5. Decide pipelineName:
        //    - if --name is provided → use name
        //    - if --file is provided → use file basename without extension
        String pipelineNameValue;
        if (name != null) {
            pipelineNameValue = name;
        } else if (file != null) {
            File f = new File(file);
            String base = f.getName();
            int dot = base.lastIndexOf('.');
            pipelineNameValue = (dot > 0) ? base.substring(0, dot) : base;
        } else {
            // Should not happen due to validateExclusiveFlags, but be safe
            pipelineNameValue = "";
        }

        String projectRoot = new File(System.getProperty("user.dir")).getAbsolutePath();

        // 6. Build JSON payload using EFFECTIVE branch & commit
        String jsonPayload = String.format(
                "{ \"pipelineName\": \"%s\", " +
                        "\"pipelineYaml\": %s, " +
                        "\"branch\": \"%s\", " +
                        "\"commit\": \"%s\", " +
                        "\"projectRoot\": \"%s\" }",
                pipelineNameValue,
                pipelineYamlJson,
                effectiveBranch,
                effectiveCommit,
                projectRoot
        );

        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.MINUTES)
                .build();

        try {
            Request request = new Request.Builder()
                    .url(SERVER_URL)
                    .post(RequestBody.create(jsonPayload, JSON))
                    .build();

            try (Response response = client.newCall(request).execute()) {
                if (response == null) {
                    System.err.println("Null response from server.");
                    return;
                }

                ResponseBody respBody = response.body();
                if (respBody == null) {
                    System.err.println("Empty response body.");
                    return;
                }

                String responseText = respBody.string();
                ObjectMapper mapper = new ObjectMapper();
                JsonNode root = mapper.readTree(responseText);

                if (response.isSuccessful()) {
                    System.out.println("Pipeline triggered successfully.");
                    System.out.println(responseText);

                    if (root.has("runId")) {
                        String runId = root.get("runId").asText();
                        pollStatus(runId, 60, 5000);
                    }
                } else {
                    System.err.println("Server error: " + response.code());
                    System.err.println(responseText);
                }
            }
        } catch (IOException e) {
            System.err.println("Connection error: " + e.getMessage());
        }
    }

    /**
     * Ensures that exactly one of --name or --file is provided.
     */
    private boolean validateExclusiveFlags() {
        boolean hasName = (name != null);
        boolean hasFile = (file != null);

        if (hasName == hasFile) {
            System.err.println("You must provide exactly one of --name or --file.");
            return false;
        }
        return true;
    }

    /**
     * Validates local Git state based on spec:
     * - effectiveBranch = CLI --branch or "main" if omitted; must match local branch
     * - effectiveCommit = CLI --commit or local HEAD if omitted; must match local commit
     */
    private boolean validateGitState(String localBranch,
                                     String localCommit,
                                     String effectiveBranch,
                                     String effectiveCommit) {

        // Branch must always match effectiveBranch
        if (!effectiveBranch.equals(localBranch)) {
            System.err.println("Branch mismatch.");
            System.err.println("  Local:    " + localBranch);
            System.err.println("  Expected: " + effectiveBranch);
            return false;
        }

        // Commit must always match effectiveCommit (even if it's defaulted)
        if (!effectiveCommit.equals(localCommit)) {
            System.err.println("Commit mismatch.");
            System.err.println("  Local:    " + localCommit);
            System.err.println("  Expected: " + effectiveCommit);
            return false;
        }

        return true;
    }

    /**
     * Executes a shell command and returns trimmed output.
     * (Currently unused for Git; JGit is preferred.)
     */
    private String exec(String... cmd) {
        try {
            Process process = new ProcessBuilder(cmd)
                    .directory(new File(System.getProperty("user.dir")))
                    .start();

            try (BufferedReader reader =
                         new BufferedReader(new InputStreamReader(
                                 process.getInputStream(),
                                 StandardCharsets.UTF_8))) {
                process.waitFor();
                return reader.readLine();
            }
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            return "";
        }
    }

    /**
     * Opens the Git repository located at or above the current working directory.
     */
    private Repository openRepository() {
        try {
            FileRepositoryBuilder builder = new FileRepositoryBuilder();
            return builder
                    .findGitDir(new File(System.getProperty("user.dir")))
                    .readEnvironment()
                    .build();
        } catch (IOException e) {
            System.err.println("Unable to open Git repository: " + e.getMessage());
            return null;
        }
    }

    /**
     * Resolves the currently checked-out Git branch using JGit.
     */
    private String resolveLocalBranch() {
        Repository repo = openRepository();
        if (repo == null) {
            return "";
        }

        try {
            String fullBranch = repo.getBranch();

            if (fullBranch == null) {
                return "";
            }

            return fullBranch.trim();

        } catch (IOException e) {
            return "";
        }
    }

    /**
     * Resolves the current commit hash using JGit.
     */
    private String resolveLocalCommit() {
        Repository repo = openRepository();
        if (repo == null) {
            return "";
        }

        try {
            ObjectId head = repo.resolve("HEAD");
            return head == null ? "" : head.getName().trim();
        } catch (IOException e) {
            return "";
        }
    }

    /**
     * Polls server for run completion.
     */
    public void pollStatus(String runId, int maxPolls, int intervalMs) {
        OkHttpClient client = new OkHttpClient();
        ObjectMapper mapper = new ObjectMapper();

        System.out.println("Waiting for pipeline " + runId + "...");

        for (int i = 0; i < maxPolls; i++) {
            try {
                String statusUrl = SERVER_URL + "/" + runId + "/status";
                Request req = new Request.Builder()
                        .url(statusUrl)
                        .get()
                        .build();

                try (Response resp = client.newCall(req).execute()) {

                    if (resp == null) {
                        Thread.sleep(intervalMs);
                        continue;
                    }

                    ResponseBody body = resp.body();
                    if (body == null) {
                        Thread.sleep(intervalMs);
                        continue;
                    }

                    String json = body.string();
                    JsonNode root = mapper.readTree(json);

                    JsonNode statusNode = root.get("status");
                    String status = statusNode != null ? statusNode.asText() : "UNKNOWN";

                    System.out.println("Status: " + status);

                    if ("SUCCESS".equals(status) || "FAILED".equals(status)) {
                        System.out.println("Final Result:");
                        System.out.println(json);
                        return;
                    }
                }

                Thread.sleep(intervalMs);

            } catch (IOException | InterruptedException e) {
                return;
            }
        }

        System.out.println("Timeout waiting for result.");
    }
}
