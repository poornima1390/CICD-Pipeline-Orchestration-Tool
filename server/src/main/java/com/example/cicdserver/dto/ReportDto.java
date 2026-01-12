package com.example.cicdserver.dto;

import com.example.cicdserver.model.JobRun;
import com.example.cicdserver.model.PipelineRun;
import com.example.cicdserver.model.StageRun;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.stream.Collectors;

/**
 * Comprehensive data transfer object for generating structured pipeline execution reports.
 * Provides hierarchical report generation capabilities at multiple granularity levels,
 * from pipeline-wide summaries to individual job details. All reports are structured
 * as consistent JSON-compatible maps with standardized field naming and date formatting.
 * 
 * The class includes static factory methods for creating different report types,
 * ensuring consistent data structure and formatting across all reporting endpoints.
 */

public class ReportDto {
    /**
     * Structured report data organized as nested maps for JSON serialization.
     * The map structure varies based on report type but maintains consistent
     * field naming and hierarchical organization for client consumption.
     */
    private Map<String, Object> report;

    /** 
     * Defensive-copy constructor (replaces Lombok @AllArgsConstructor)
     */
    public ReportDto(Map<String, Object> report) {
        this.report = new LinkedHashMap<>(report);
    }

    /**
     * Defensive-copy SETTER to satisfy SpotBugs.
     */
    public void setReport(Map<String, Object> report) {
        this.report = new LinkedHashMap<>(report);
    }

    /**
     * Defensive-copy getter to satisfy SpotBugs.
     */
    public Map<String, Object> getReport() {
        return new LinkedHashMap<>(this.report);
    }

    /**
     * Formats LocalDateTime objects into ISO-standard string representation.
     * Provides consistent timestamp formatting across all report outputs and
     * handles null values gracefully for incomplete executions.
     * 
     * @param t DateTime object to format, may be null for pending operations
     * @return ISO-formatted date string or "N/A" for null input
     */
    public static String fmt(LocalDateTime t) {
        return t == null ? "N/A" : t.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }

    /**
     * Generates a pipeline-level summary report with multiple execution runs.
     * Creates a high-level overview showing execution history, status trends,
     * and timing information across all runs of a specific pipeline. Useful for
     * dashboards and pipeline reliability analysis.
     * 
     * @param pipeline Name of the pipeline to generate summary for
     * @param runs List of pipeline run entities to include in summary
     * @return Report DTO containing pipeline summary with run history
     */
    public static ReportDto fromPipelineRuns(String pipeline, List<PipelineRun> runs) {
        List<Map<String, Object>> summaries = runs.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("run-no", r.getRunNo());
            m.put("status", r.getStatus().name());
            m.put("git-branch", r.getBranch());
            m.put("git-hash", r.getCommit());
            m.put("start", fmt(r.getStartedAt()));
            m.put("end", fmt(r.getCompletedAt()));
            return m;
        }).collect(Collectors.toList());

        return new ReportDto(Map.of("pipeline", pipeline, "runs", summaries));
    }

    /**
     * Generates a detailed report for a specific pipeline run with stage breakdown.
     * Provides comprehensive execution details including all stages, their statuses,
     * timing information, and contained jobs. This is the most complete report type
     * for analyzing individual pipeline executions from start to finish.
     * 
     * @param run Pipeline run entity to report on
     * @param stages List of stage runs belonging to this pipeline execution
     * @param stageJobs Mapping of stage names to their job execution details
     * @return Report DTO with complete pipeline run hierarchy and execution details
     */
    public static ReportDto fromSingleRunWithStages(PipelineRun run,
                                                    List<StageRun> stages,
                                                    Map<String, List<Map<String, Object>>> stageJobs) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("pipeline", run.getPipelineName());
        root.put("run-no", run.getRunNo());
        root.put("status", run.getStatus().name());
        root.put("start", fmt(run.getStartedAt()));
        root.put("end", fmt(run.getCompletedAt()));

        List<Map<String, Object>> stageList = stages.stream().map(s -> {
            Map<String, Object> st = new LinkedHashMap<>();
            st.put("name", s.getStageName());
            st.put("status", s.getStatus().name());
            st.put("start", fmt(s.getStartedAt()));
            st.put("end", fmt(s.getCompletedAt()));
            st.put("jobs", stageJobs.getOrDefault(s.getStageName(), List.of()));
            return st;
        }).collect(Collectors.toList());

        root.put("stages", stageList);
        return new ReportDto(root);
    }

    /**
     * Generates a focused report for a specific stage within a pipeline run.
     * Provides stage-level execution context along with all jobs contained within
     * the stage. Useful for analyzing stage performance and debugging stage-specific
     * issues without the overhead of full pipeline run details.
     * 
     * @param run Parent pipeline run containing the stage
     * @param stage Specific stage run entity to report on
     * @param jobs List of job runs belonging to this stage
     * @return Report DTO with stage execution details and contained jobs
     */
    public static ReportDto fromStageWithEntity(PipelineRun run, StageRun stage, List<JobRun> jobs) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("pipeline", run.getPipelineName());
        root.put("run-no", run.getRunNo());

        Map<String, Object> stageMap = new LinkedHashMap<>();
        stageMap.put("name", stage.getStageName());
        stageMap.put("status", stage.getStatus().name());
        stageMap.put("start", fmt(stage.getStartedAt()));
        stageMap.put("end", fmt(stage.getCompletedAt()));

        List<Map<String, Object>> jobList = jobs.stream().map(j -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", j.getJobName());
            m.put("status", j.getStatus().name());
            m.put("start", fmt(j.getStartedAt()));
            m.put("end", fmt(j.getCompletedAt()));
            m.put("allow_failure", j.isAllowFailure()); 
            return m;
        }).collect(Collectors.toList());

        stageMap.put("jobs", jobList);

        root.put("stage", stageMap);
        return new ReportDto(root);
    }

    /**
     * Generates a granular report for a specific job within a stage and pipeline run.
     * Provides the most detailed execution view focusing on a single job's execution
     * within its stage and pipeline context. Ideal for debugging individual job failures
     * or analyzing job performance characteristics.
     * 
     * @param run Parent pipeline run containing the job
     * @param stage Parent stage run containing the job
     * @param job Specific job run entity to report on
     * @return Report DTO with job execution details in hierarchical context
     */
    public static ReportDto fromJobWithEntity(PipelineRun run, StageRun stage, JobRun job) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("pipeline", run.getPipelineName());
        root.put("run-no", run.getRunNo());

        Map<String, Object> stageMap = new LinkedHashMap<>();
        stageMap.put("name", stage.getStageName());
        stageMap.put("status", stage.getStatus().name());
        stageMap.put("start", fmt(stage.getStartedAt()));
        stageMap.put("end", fmt(stage.getCompletedAt()));

        Map<String, Object> jobMap = new LinkedHashMap<>();
        jobMap.put("name", job.getJobName());
        jobMap.put("status", job.getStatus().name());
        jobMap.put("start", fmt(job.getStartedAt()));
        jobMap.put("end", fmt(job.getCompletedAt()));
        jobMap.put("allow_failure", job.isAllowFailure());


        stageMap.put("job", jobMap);
        root.put("stage", stageMap);
        return new ReportDto(root);
    }
}