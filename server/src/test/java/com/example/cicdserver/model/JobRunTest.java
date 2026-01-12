package com.example.cicdserver.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class JobRunTest {

    @Test
    void builderAndGettersWorkAndAllowFailureDefaultIsFalse() {
        PipelineRun pipelineRun = PipelineRun.builder()
                .pipelineName("pipeline-a")
                .runNo(1)
                .status(PipelineRun.Status.QUEUED)
                .build();

        StageRun stageRun = StageRun.builder()
                .pipeline("pipeline-a")
                .stageName("build")
                .status(StageRun.Status.RUNNING)
                .build();

        LocalDateTime start = LocalDateTime.now().minusSeconds(5);
        LocalDateTime end = LocalDateTime.now();

        JobRun jobRun = JobRun.builder()
                .pipelineRun(pipelineRun)
                .stageRun(stageRun)
                .pipeline(pipelineRun.getPipelineName())
                .stage(stageRun.getStageName())
                .jobName("compile")
                .status(JobRun.Status.RUNNING)
                .logs("output")
                .startedAt(start)
                .completedAt(end)
                .durationSec(5L)
                .build();

        assertNotNull(jobRun);
        assertEquals("pipeline-a", jobRun.getPipeline());
        assertEquals("build", jobRun.getStage());
        assertEquals("compile", jobRun.getJobName());
        assertEquals(JobRun.Status.RUNNING, jobRun.getStatus());
        assertEquals("output", jobRun.getLogs());
        assertEquals(start, jobRun.getStartedAt());
        assertEquals(end, jobRun.getCompletedAt());
        assertEquals(5L, jobRun.getDurationSec());

        // default builder value
        JobRun defaultAllow = JobRun.builder()
                .pipeline("p")
                .stage("s")
                .jobName("j")
                .status(JobRun.Status.SUCCESS)
                .build();
        assertFalse(defaultAllow.isAllowFailure(), "allowFailure should default to false");
    }

    @Test
    void equalsAndHashCodeConsiderFieldValues() {
        JobRun a = JobRun.builder()
                .pipeline("p")
                .stage("s")
                .jobName("j")
                .status(JobRun.Status.SUCCESS)
                .logs("l")
                .build();

        JobRun b = JobRun.builder()
                .pipeline("p")
                .stage("s")
                .jobName("j")
                .status(JobRun.Status.SUCCESS)
                .logs("l")
                .build();

        assertEquals(a, b);
                assertEquals(a.hashCode(), b.hashCode());
        }
}
