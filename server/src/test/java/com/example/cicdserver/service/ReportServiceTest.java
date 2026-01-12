package com.example.cicdserver.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.example.cicdserver.dto.ReportDto;
import com.example.cicdserver.model.JobRun;
import com.example.cicdserver.model.PipelineRun;
import com.example.cicdserver.model.StageRun;
import com.example.cicdserver.repository.JobRunRepository;
import com.example.cicdserver.repository.PipelineRunRepository;
import com.example.cicdserver.repository.StageRunRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/**
 * Unit tests for ReportService ensuring coverage of all report
 * generation paths including pipeline summaries, run reports,
 * stage reports, and job reports.
 */
class ReportServiceTest {

    private PipelineRunRepository pipelineRunRepo;
    private StageRunRepository stageRunRepo;
    private JobRunRepository jobRunRepo;

    private ReportService reportService;

    @BeforeEach
    void setup() {
        pipelineRunRepo = Mockito.mock(PipelineRunRepository.class);
        stageRunRepo = Mockito.mock(StageRunRepository.class);
        jobRunRepo = Mockito.mock(JobRunRepository.class);

        reportService =
                new ReportService(pipelineRunRepo, stageRunRepo, jobRunRepo);
    }

    // --------------------------------------------------------------------
    //  PIPELINE SUMMARY
    // --------------------------------------------------------------------
    @Test
    void testGetPipelineSummary() {
        PipelineRun run1 = new PipelineRun();
        run1.setRunNo(1);
        run1.setBranch("main");
        run1.setCommit("abc");
        run1.setStatus(PipelineRun.Status.SUCCESS);
        run1.setStartedAt(LocalDateTime.now());
        run1.setCompletedAt(LocalDateTime.now());

        when(pipelineRunRepo.findByPipelineNameOrderByStartedAtDesc("pipe"))
                .thenReturn(List.of(run1));

        ReportDto dto = reportService.getPipelineSummary("pipe");
        assertEquals("pipe", dto.getReport().get("pipeline"));
    }

    // --------------------------------------------------------------------
    //  PIPELINE RUN REPORT
    // --------------------------------------------------------------------
    @Test
    void testGetPipelineRunSuccess() {
        PipelineRun run = new PipelineRun();
        run.setId(10L);
        run.setPipelineName("pipe");
        run.setRunNo(2);
        run.setStatus(PipelineRun.Status.SUCCESS);
        run.setBranch("main");
        run.setCommit("abc");
        run.setStartedAt(LocalDateTime.now());

        StageRun stage = new StageRun();
        stage.setId(20L);
        stage.setStageName("build");
        stage.setStatus(StageRun.Status.SUCCESS);
        stage.setStartedAt(LocalDateTime.now());
        stage.setPipelineRun(run);

        JobRun job = new JobRun();
        job.setJobName("compile");
        job.setStatus(JobRun.Status.SUCCESS);
        job.setAllowFailure(false);
        job.setStageRun(stage);
        job.setPipelineRun(run);
        job.setStartedAt(LocalDateTime.now());

        when(pipelineRunRepo.findByPipelineNameAndRunNo("pipe", 2))
                .thenReturn(Optional.of(run));

        when(stageRunRepo.findByPipelineRunIdOrderByStartedAtAsc(10L))
                .thenReturn(List.of(stage));

        when(jobRunRepo.findByStageRunIdOrderByIdAsc(20L))
                .thenReturn(List.of(job));

        ReportDto dto = reportService.getPipelineRun("pipe", 2);
        assertEquals("pipe", dto.getReport().get("pipeline"));
    }

    @Test
    void testGetPipelineRunNotFound() {
        when(pipelineRunRepo.findByPipelineNameAndRunNo("pipe", 99))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                reportService.getPipelineRun("pipe", 99));
    }

    // --------------------------------------------------------------------
    //  STAGE REPORT
    // --------------------------------------------------------------------
    @Test
    void testGetStageReportSuccess() {
        PipelineRun run = new PipelineRun();
        run.setId(1L);
        run.setPipelineName("pipe");
        run.setRunNo(1);

        StageRun stage = new StageRun();
        stage.setId(5L);
        stage.setStageName("test");
        stage.setStatus(StageRun.Status.SUCCESS);
        stage.setPipelineRun(run);

        JobRun job = new JobRun();
        job.setJobName("unit");
        job.setStageRun(stage);
        job.setPipelineRun(run);
        job.setStatus(JobRun.Status.SUCCESS);

        when(pipelineRunRepo.findByPipelineNameAndRunNo("pipe", 1))
                .thenReturn(Optional.of(run));

        when(stageRunRepo.findByPipelineRunIdAndStageName(1L, "test"))
                .thenReturn(Optional.of(stage));

        when(jobRunRepo.findByStageRunIdOrderByIdAsc(5L))
                .thenReturn(List.of(job));

        ReportDto dto = reportService.getStageReport("pipe", 1, "test");
        assertEquals("pipe", dto.getReport().get("pipeline"));
    }

    @Test
    void testGetStageReportMissingStage() {
        PipelineRun run = new PipelineRun();
        run.setId(1L);

        when(pipelineRunRepo.findByPipelineNameAndRunNo("p", 1))
                .thenReturn(Optional.of(run));
        when(stageRunRepo.findByPipelineRunIdAndStageName(1L, "missing"))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                reportService.getStageReport("p", 1, "missing"));
    }

    @Test
    void testGetStageReportMissingPipelineRun() {
        when(pipelineRunRepo.findByPipelineNameAndRunNo("p", 1))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                reportService.getStageReport("p", 1, "stage"));
    }

    // --------------------------------------------------------------------
    //  JOB REPORT
    // --------------------------------------------------------------------
    @Test
    void testGetJobReportSuccess() {
        PipelineRun run = new PipelineRun();
        run.setId(50L);
        run.setPipelineName("pipe");

        StageRun stage = new StageRun();
        stage.setId(60L);
        stage.setStageName("deploy");
        stage.setStatus(StageRun.Status.SUCCESS);
        stage.setPipelineRun(run);

        JobRun job = new JobRun();
        job.setJobName("publish");
        job.setStageRun(stage);
        job.setPipelineRun(run);
        job.setStatus(JobRun.Status.SUCCESS);

        when(pipelineRunRepo.findByPipelineNameAndRunNo("pipe", 3))
                .thenReturn(Optional.of(run));

        when(stageRunRepo.findByPipelineRunIdAndStageName(50L, "deploy"))
                .thenReturn(Optional.of(stage));

        when(jobRunRepo.findByStageRunIdOrderByIdAsc(60L))
                .thenReturn(List.of(job));

        ReportDto dto = reportService.getJobReport("pipe", 3, "deploy", "publish");
        assertEquals("pipe", dto.getReport().get("pipeline"));
    }

    @Test
    void testGetJobReportMissingJob() {
        PipelineRun run = new PipelineRun();
        run.setId(10L);

        StageRun stage = new StageRun();
        stage.setId(20L);
        stage.setPipelineRun(run);

        when(pipelineRunRepo.findByPipelineNameAndRunNo("pipe", 2))
                .thenReturn(Optional.of(run));
        when(stageRunRepo.findByPipelineRunIdAndStageName(10L, "build"))
                .thenReturn(Optional.of(stage));
        when(jobRunRepo.findByStageRunIdOrderByIdAsc(20L))
                .thenReturn(List.of());

        assertThrows(IllegalArgumentException.class, () ->
                reportService.getJobReport("pipe", 2, "build", "missing"));
    }

    @Test
    void testGetJobReportMissingStage() {
        PipelineRun run = new PipelineRun();
        run.setId(10L);

        when(pipelineRunRepo.findByPipelineNameAndRunNo("pipe", 2))
                .thenReturn(Optional.of(run));
        when(stageRunRepo.findByPipelineRunIdAndStageName(10L, "nope"))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                reportService.getJobReport("pipe", 2, "nope", "job"));
    }

    @Test
    void testGetJobReportMissingPipelineRun() {
        when(pipelineRunRepo.findByPipelineNameAndRunNo("pipe", 2))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                reportService.getJobReport("pipe", 2, "test", "job"));
    }
}
