package com.example.cicdserver.dto;

import com.example.cicdserver.model.JobRun;
import com.example.cicdserver.model.PipelineRun;
import com.example.cicdserver.model.StageRun;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;


/**
 * Unit tests for ReportDto.
 * Covers all factory methods and ensures structures match expectations.
 */
class ReportDtoTest {

    private PipelineRun mockPipelineRun(String name, int runNo,
                                        PipelineRun.Status status,
                                        String branch, String commit,
                                        LocalDateTime start, LocalDateTime end) {

        PipelineRun r = new PipelineRun();
        r.setPipelineName(name);
        r.setRunNo(runNo);
        r.setStatus(status);
        r.setBranch(branch);
        r.setCommit(commit);
        r.setStartedAt(start);
        r.setCompletedAt(end);
        return r;
    }

    private StageRun mockStageRun(String name, StageRun.Status status,
                                  LocalDateTime start, LocalDateTime end) {
        StageRun s = new StageRun();
        s.setStageName(name);
        s.setStatus(status);
        s.setStartedAt(start);
        s.setCompletedAt(end);
        return s;
    }

    private JobRun mockJobRun(String name, JobRun.Status status,
                              LocalDateTime start, LocalDateTime end,
                              boolean allowFailure) {
        JobRun j = new JobRun();
        j.setJobName(name);
        j.setStatus(status);
        j.setStartedAt(start);
        j.setCompletedAt(end);
        j.setAllowFailure(allowFailure);
        return j;
    }

    @Test
    void testFmt() {
        assertEquals("N/A", ReportDto.fmt(null));

        LocalDateTime now = LocalDateTime.of(2025, 1, 1, 10, 20);
        String formatted = ReportDto.fmt(now);
        assertTrue(formatted.startsWith("2025-01-01T10:20"));
    }

    @Test
    void testFromPipelineRuns() {
        LocalDateTime t = LocalDateTime.of(2025, 1, 1, 10, 0);

        PipelineRun r1 = mockPipelineRun(
                "pipeline",
                1,
                PipelineRun.Status.SUCCESS,
                "main",
                "abc123",
                t,
                t.plusMinutes(10));

        PipelineRun r2 = mockPipelineRun(
                "pipeline",
                2,
                PipelineRun.Status.FAILED,
                "main",
                "def456",
                t.plusHours(1),
                t.plusHours(1).plusMinutes(5));

        ReportDto dto = ReportDto.fromPipelineRuns("pipeline", List.of(r1, r2));

        Map<String, Object> report = dto.getReport();
        assertEquals("pipeline", report.get("pipeline"));

        List<?> runs = (List<?>) report.get("runs");
        assertEquals(2, runs.size());

        Map<?, ?> first = (Map<?, ?>) runs.get(0);
        assertEquals(1, first.get("run-no"));
        assertEquals("SUCCESS", first.get("status"));
    }

    @Test
    void testFromSingleRunWithStages() {
        LocalDateTime base = LocalDateTime.of(2025, 2, 2, 12, 0);

        PipelineRun run = mockPipelineRun(
                "mypipe", 3,
                PipelineRun.Status.RUNNING,
                "dev", "abcd",
                base, null);

        StageRun s1 = mockStageRun("build", StageRun.Status.SUCCESS, base, base.plusMinutes(2));
        StageRun s2 = mockStageRun("test", StageRun.Status.FAILED, base.plusMinutes(3), base.plusMinutes(5));

        Map<String, List<Map<String, Object>>> stageJobs = new LinkedHashMap<>();
        stageJobs.put("build", List.of(Map.of("name", "compile")));
        stageJobs.put("test", List.of(Map.of("name", "unit")));

        ReportDto dto = ReportDto.fromSingleRunWithStages(run, List.of(s1, s2), stageJobs);

        Map<String, Object> report = dto.getReport();
        assertEquals("mypipe", report.get("pipeline"));
        assertEquals(3, report.get("run-no"));
        assertEquals("RUNNING", report.get("status"));

        List<?> stageList = (List<?>) report.get("stages");
        assertEquals(2, stageList.size());

        Map<?, ?> firstStage = (Map<?, ?>) stageList.get(0);
        assertEquals("build", firstStage.get("name"));
        assertEquals("SUCCESS", firstStage.get("status"));
        assertEquals(1, ((List<?>) firstStage.get("jobs")).size());
    }

    @Test
    void testFromStageWithEntity() {
        LocalDateTime t = LocalDateTime.of(2025, 3, 3, 13, 0);

        PipelineRun run = mockPipelineRun("pipe", 5,
                PipelineRun.Status.SUCCESS,
                "main", "c0fefe",
                t, t.plusMinutes(20));

        StageRun stage = mockStageRun(
                "deploy", StageRun.Status.RUNNING,
                t, null);

        JobRun j1 = mockJobRun("upload", JobRun.Status.SUCCESS, t, t.plusMinutes(1), false);
        JobRun j2 = mockJobRun("notify", JobRun.Status.FAILED, t, t.plusMinutes(2), true);

        ReportDto dto = ReportDto.fromStageWithEntity(run, stage, List.of(j1, j2));
        Map<String, Object> report = dto.getReport();

        assertEquals("pipe", report.get("pipeline"));
        assertEquals(5, report.get("run-no"));

        Map<?, ?> stageMap = (Map<?, ?>) report.get("stage");
        assertEquals("deploy", stageMap.get("name"));

        List<?> jobs = (List<?>) stageMap.get("jobs");
        assertEquals(2, jobs.size());

        Map<?, ?> firstJob = (Map<?, ?>) jobs.get(0);
        assertEquals("upload", firstJob.get("name"));
        assertEquals(false, firstJob.get("allow_failure"));
    }

    @Test
    void testFromJobWithEntity() {
        LocalDateTime t = LocalDateTime.of(2025, 4, 4, 14, 0);

        PipelineRun run = mockPipelineRun("p", 7,
                PipelineRun.Status.FAILED,
                "dev", "deadbeef",
                t, t.plusMinutes(10));

        StageRun stage = mockStageRun("test", StageRun.Status.SUCCESS,
                t, t.plusMinutes(3));

        JobRun job = mockJobRun("lint", JobRun.Status.FAILED,
                t, t.plusMinutes(1), true);

        ReportDto dto = ReportDto.fromJobWithEntity(run, stage, job);
        Map<String, Object> report = dto.getReport();

        assertEquals("p", report.get("pipeline"));
        assertEquals(7, report.get("run-no"));

        Map<?, ?> stageMap = (Map<?, ?>) report.get("stage");
        assertEquals("test", stageMap.get("name"));

        Map<?, ?> jobMap = (Map<?, ?>) stageMap.get("job");
        assertEquals("lint", jobMap.get("name"));
        assertEquals(true, jobMap.get("allow_failure"));
    }
}
