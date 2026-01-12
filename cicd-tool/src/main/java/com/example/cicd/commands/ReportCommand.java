package com.example.cicd.commands;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

/**
 * The ReportCommand class provides detailed reports
 * for pipelines, runs, stages, and jobs.
 *
 * Supported options:
 *  - cicd report --pipeline name
 *  - cicd report --pipeline name --run runNo
 *  - cicd report --pipeline name --run runNo --stage stageNo
 *  - cicd report --pipeline name --run runNo --stage stageNo --job jobNo
 *
 * Displays YAML-like output with run status, timestamps,
 * Git details, stages, and jobs.
 */
@Command(name = "report", description = "Display reports for pipelines, runs, stages, and jobs.")
public class ReportCommand implements Runnable {

    @Option(names = "--pipeline", description = "Pipeline name", required = true)
    private String pipeline;

    @Option(names = "--run", description = "Run number", required = false)
    private Integer runNo;

    @Option(names = "--stage", description = "Stage name", required = false)
    private String stage;

    @Option(names = "--job", description = "Job name", required = false)
    private String job;

    private static final String BASE_URL = "http://localhost:8080/api/report";
    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.MINUTES)
            .build();

    @Override
    public void run() {
        try {
            if (!validateOptions()) {
                return;
            }

            String url = buildUrl();
            System.out.println("📡 Fetching report: " + url);

            Request request = new Request.Builder().url(url).get().build();

            try (Response response = client.newCall(request).execute()) {
                if (response == null) {
                    System.err.println("❌ No response from server.");
                    return;
                }

                ResponseBody body = response.body();
                String responseText = (body != null) ? body.string() : "No response body";

                if (response.isSuccessful()) {
                    printFormatted(responseText);
                } else {
                    System.err.printf("❌ Server returned %d: %s%n", response.code(), responseText);
                }
            }
        } catch (IOException e) {
            System.err.println("⚠️ Failed to connect to server: " + e.getMessage());
        }
    }

    /**
     * Validates logical consistency of options.
     */
    private boolean validateOptions() {
        if (stage != null && runNo == null) {
            System.err.println("❌ --stage requires --run.");
            return false;
        }
        if (job != null && (stage == null || runNo == null)) {
            System.err.println("❌ --job requires both --stage and --run.");
            return false;
        }
        return true;
    }

    /**
     * Builds the appropriate endpoint URL based on the options.
     */
    private String buildUrl() {
        StringBuilder url = new StringBuilder(BASE_URL);
        url.append("/pipeline/").append(pipeline);

        if (runNo != null) {
            url.append("/run/").append(runNo);
            if (stage != null) {
                url.append("/stage/").append(stage);
                if (job != null) {
                    url.append("/job/").append(job);
                }
            }
        }
        return url.toString();
    }

    /**
     * Prints the report data with a YAML-like structure.
     */
    private void printFormatted(String json) {
        // For now, just raw output; later we’ll parse and pretty-print
        System.out.println("\n===== 🧾 CI/CD Report =====");
        System.out.println(json);
        System.out.println("===========================\n");
    }
}
