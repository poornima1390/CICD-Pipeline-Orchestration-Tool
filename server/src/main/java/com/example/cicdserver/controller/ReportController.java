package com.example.cicdserver.controller;

import com.example.cicdserver.dto.ReportDto;
import com.example.cicdserver.service.ReportService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


import java.util.Map;

/**
 * REST controller for generating and retrieving detailed execution reports from the CI/CD system.
 * Provides hierarchical reporting endpoints that allow clients to drill down from pipeline-level
 * summaries to individual job execution details. All reports are returned as formatted JSON
 * for easy consumption by both humans and automated tools.
 * 
 * The controller works with ReportService to build structured report data and ensures
 * consistent JSON formatting across all reporting endpoints for better client compatibility.
 */

@RestController
@RequestMapping("/api/report")
public class ReportController {

    private final ReportService reportService;
    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * Constructs a ReportController with the required ReportService dependency.
     * 
     * @param reportService Service responsible for generating pipeline execution reports
     */
    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /** 
     * Fetch summary of all runs for a given pipeline.
     * Example: GET /api/report/pipeline/pipeline.yaml
     * 
     * @param pipeline Name of the pipeline to generate summary for
     * @return Formatted JSON report containing pipeline execution summary
     * @throws JsonProcessingException if report data cannot be serialized to JSON
     */
    @GetMapping("/pipeline/{pipeline}")
    public ResponseEntity<String> getPipelineSummary(@PathVariable String pipeline) throws JsonProcessingException {
        ReportDto report = reportService.getPipelineSummary(pipeline);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(prettyJson(Map.of("report", report.getReport())));
    }

    /** 
     * Fetch detailed report for a specific pipeline run.
     * Example: GET /api/report/pipeline/pipeline.yaml/run/1
     * 
     * @param pipeline Name of the pipeline that was executed
     * @param runNo Specific run number to retrieve details for
     * @return Formatted JSON report with complete run execution details
     * @throws JsonProcessingException if report data cannot be serialized to JSON
     */
    @GetMapping("/pipeline/{pipeline}/run/{runNo}")
    public ResponseEntity<String> getPipelineRun(
            @PathVariable String pipeline,
            @PathVariable int runNo) throws JsonProcessingException {

        ReportDto report = reportService.getPipelineRun(pipeline, runNo);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(prettyJson(Map.of("report", report.getReport())));
    }

    /** 
     * Fetch report for a specific stage in a pipeline run.
     * Example: GET /api/report/pipeline/pipeline.yaml/run/1/stage/build
     * 
     * @param pipeline Name of the pipeline containing the stage
     * @param runNo Run number identifying the specific execution
     * @param stage Name of the stage to retrieve report for
     * @return Formatted JSON report with stage execution details
     * @throws JsonProcessingException if report data cannot be serialized to JSON
     */
    @GetMapping("/pipeline/{pipeline}/run/{runNo}/stage/{stage}")
    public ResponseEntity<String> getStageReport(
            @PathVariable String pipeline,
            @PathVariable int runNo,
            @PathVariable String stage) throws JsonProcessingException {

        ReportDto report = reportService.getStageReport(pipeline, runNo, stage);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(prettyJson(Map.of("report", report.getReport())));
    }

    /** 
     * Fetch report for a specific job within a stage of a pipeline run.
     * Example: GET /api/report/pipeline/pipeline.yaml/run/1/stage/build/job/compile
     * 
     * @param pipeline Name of the pipeline containing the job
     * @param runNo Run number identifying the specific execution
     * @param stage Name of the stage containing the job
     * @param job Name of the specific job to retrieve report for
     * @return Formatted JSON report with complete job execution details
     * @throws JsonProcessingException if report data cannot be serialized to JSON
     */
    @GetMapping("/pipeline/{pipeline}/run/{runNo}/stage/{stage}/job/{job}")
    public ResponseEntity<String> getJobReport(
            @PathVariable String pipeline,
            @PathVariable int runNo,
            @PathVariable String stage,
            @PathVariable String job) throws JsonProcessingException {

        ReportDto report = reportService.getJobReport(pipeline, runNo, stage, job);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_JSON)
            .body(prettyJson(Map.of("report", report.getReport())));
    }

    // --- Utility method for consistent pretty JSON ---
    private String prettyJson(Object data) throws JsonProcessingException {
        return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(data);
    }
}