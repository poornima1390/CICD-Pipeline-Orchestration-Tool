package com.example.cicdserver.service;

import com.example.cicdserver.dto.ReportDto;
import com.example.cicdserver.model.JobRun;
import com.example.cicdserver.model.PipelineRun;
import com.example.cicdserver.model.StageRun;
import com.example.cicdserver.repository.JobRunRepository;
import com.example.cicdserver.repository.PipelineRunRepository;
import com.example.cicdserver.repository.StageRunRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Service responsible for generating comprehensive pipeline execution reports
 * at various hierarchical levels within the CI/CD system.
 * 
 * This service aggregates data from multiple repository layers to build
 * structured reports that provide visibility into pipeline execution history,
 * stage progression, and individual job performance. It handles the complex
 * relationships between pipeline runs, stage runs, and job runs to deliver
 * coherent reporting data for both high-level dashboards and detailed
 * execution analysis.
 * 
 * The service supports four levels of reporting granularity:
 * - Pipeline summary: Overview of all execution runs for a pipeline
 * - Pipeline run: Detailed breakdown of a specific execution with stages and jobs
 * - Stage report: Focused view of a specific stage within a pipeline run
 * - Job report: Granular details for an individual job execution
 * 
 * All reports are returned as structured ReportDto objects that ensure
 * consistent JSON formatting and hierarchical data organization for client consumption.
 */
@Service
@RequiredArgsConstructor
public class ReportService {

    private final PipelineRunRepository pipelineRunRepo;
    private final StageRunRepository stageRunRepo;
    private final JobRunRepository jobRunRepo;

    /**
     * Generates a summary report of all execution runs for a specific pipeline.
     * Provides a high-level overview showing the execution history, status trends,
     * and timing information across multiple runs of the same pipeline. This report
     * is ideal for dashboards and pipeline reliability analysis.
     * 
     * @param pipeline Name of the pipeline to generate summary for
     * @return Report DTO containing aggregated pipeline execution history with
     *         run summaries including status, timing, and source control information
     * @throws IllegalArgumentException if the pipeline name is invalid or no runs exist
     */
    public ReportDto getPipelineSummary(String pipeline) {
        List<PipelineRun> runs = pipelineRunRepo.findByPipelineNameOrderByStartedAtDesc(pipeline);
        return ReportDto.fromPipelineRuns(pipeline, runs);
    }

    /**
     * Generates a detailed report for a specific pipeline execution run.
     * Provides comprehensive execution details including all stages, their statuses,
     * timing information, and the complete hierarchy of contained jobs. This report
     * offers the most complete view of an individual pipeline execution from start
     * to finish, making it suitable for detailed analysis and debugging.
     * 
     * The method constructs a complex hierarchical structure that maps stages to
     * their respective jobs while maintaining execution order and status relationships.
     * 
     * @param pipeline Name of the pipeline that was executed
     * @param runNo Specific run number to retrieve details for
     * @return Report DTO with complete pipeline run hierarchy including stages
     *         and jobs with their execution details and status information
     * @throws IllegalArgumentException if the specified pipeline run is not found
     */
    public ReportDto getPipelineRun(String pipeline, int runNo) {
        PipelineRun run = pipelineRunRepo.findByPipelineNameAndRunNo(pipeline, runNo)
                .orElseThrow(() -> new IllegalArgumentException("Run not found"));

        List<StageRun> stages = stageRunRepo.findByPipelineRunIdOrderByStartedAtAsc(run.getId());
        // Build stages -> jobs structure using stage_runs + job_runs
        Map<String, List<Map<String, Object>>> stagesMap = stages.stream()
        .collect(Collectors.toMap(
                StageRun::getStageName,
                s -> {
                    List<Map<String, Object>> jobMaps = jobRunRepo
                            .findByStageRunIdOrderByIdAsc(s.getId())
                            .stream()
                            .map(j -> {
                                Map<String, Object> m = new LinkedHashMap<>();
                                m.put("name", j.getJobName());
                                m.put("status", j.getStatus().name());
                                m.put("start", ReportDto.fmt(j.getStartedAt()));
                                m.put("end", ReportDto.fmt(j.getCompletedAt()));
                                m.put("allow_failure", j.isAllowFailure());
                                return m;
                            })
                            .collect(Collectors.toList());
                    return jobMaps;
                },
                (a, b) -> a,
                LinkedHashMap::new
        ));

        return ReportDto.fromSingleRunWithStages(run, stages, stagesMap);
    }

    /**
     * Generates a focused report for a specific stage within a pipeline run.
     * Provides stage-level execution context along with all jobs contained within
     * the stage, offering a middle-ground between pipeline overview and individual
     * job details. This report is particularly useful for analyzing stage performance,
     * debugging stage-specific issues, and understanding the progression of logical
     * execution groupings.
     * 
     * @param pipeline Name of the pipeline containing the stage
     * @param runNo Run number identifying the specific execution
     * @param stage Name of the stage to retrieve report for
     * @return Report DTO with stage execution details and complete list of
     *         contained jobs with their status and timing information
     * @throws IllegalArgumentException if the specified pipeline run or stage is not found
     */
    public ReportDto getStageReport(String pipeline, int runNo, String stage) {
        PipelineRun run = pipelineRunRepo.findByPipelineNameAndRunNo(pipeline, runNo)
                .orElseThrow(() -> new IllegalArgumentException("Run not found"));

        StageRun sr = stageRunRepo.findByPipelineRunIdAndStageName(run.getId(), stage)
                .orElseThrow(() -> new IllegalArgumentException("Stage not found"));

        List<JobRun> stageJobs = jobRunRepo.findByStageRunIdOrderByIdAsc(sr.getId());

        return ReportDto.fromStageWithEntity(run, sr, stageJobs);
    }

    /**
     * Generates a granular report for a specific job within a stage and pipeline run.
     * Provides the most detailed execution view focusing on a single job's execution
     * within its stage and pipeline context. This report is ideal for debugging
     * individual job failures, analyzing job performance characteristics, and
     * examining the exact execution context of a particular build step.
     * 
     * The report maintains hierarchical context by including pipeline and stage
     * information while focusing on the specific job's execution details.
     * 
     * @param pipeline Name of the pipeline containing the job
     * @param runNo Run number identifying the specific execution
     * @param stage Name of the stage containing the job
     * @param job Name of the specific job to retrieve report for
     * @return Report DTO with job execution details presented within its
     *         hierarchical pipeline and stage context
     * @throws IllegalArgumentException if the specified pipeline run, stage, or job is not found
     */
    public ReportDto getJobReport(String pipeline, int runNo, String stage, String job) {
        PipelineRun run = pipelineRunRepo.findByPipelineNameAndRunNo(pipeline, runNo)
                .orElseThrow(() -> new IllegalArgumentException("Run not found"));

        StageRun sr = stageRunRepo.findByPipelineRunIdAndStageName(run.getId(), stage)
                .orElseThrow(() -> new IllegalArgumentException("Stage not found"));

        JobRun jobRun = jobRunRepo.findByStageRunIdOrderByIdAsc(sr.getId()).stream()
                .filter(j -> job.equalsIgnoreCase(j.getJobName()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Job not found"));

        return ReportDto.fromJobWithEntity(run, sr, jobRun);
    }
}