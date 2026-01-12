package com.example.cicdserver.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;

class PipelineRunTest {

    @Test
    void builderSetsFieldsAndStatusEnumBehavior() {
        LocalDateTime started = LocalDateTime.now().minusMinutes(1);
        LocalDateTime completed = LocalDateTime.now();

        PipelineRun pr = PipelineRun.builder()
                .pipelineName("my-pipeline")
                .pipelineFile("pipeline.yml")
                .pipelineYaml("stages: []")
                .runNo(42)
                .branch("main")
                .commit("abc123")
                .repoUrl("https://example.com/repo.git")
                .status(PipelineRun.Status.SUCCESS)
                .message("All good")
                .startedAt(started)
                .completedAt(completed)
                .build();

        assertNotNull(pr);
        assertEquals("my-pipeline", pr.getPipelineName());
        assertEquals("pipeline.yml", pr.getPipelineFile());
        assertEquals("stages: []", pr.getPipelineYaml());
        assertEquals(42, pr.getRunNo());
        assertEquals("main", pr.getBranch());
        assertEquals("abc123", pr.getCommit());
        assertEquals("https://example.com/repo.git", pr.getRepoUrl());
        assertEquals(PipelineRun.Status.SUCCESS, pr.getStatus());
        assertEquals("All good", pr.getMessage());
        assertEquals(started, pr.getStartedAt());
        assertEquals(completed, pr.getCompletedAt());

        // enum mapping/name/valueOf sanity
        assertEquals("SUCCESS", PipelineRun.Status.SUCCESS.name());
        assertEquals(PipelineRun.Status.SUCCESS, PipelineRun.Status.valueOf("SUCCESS"));
    }

    @Test
    void equalsAndHashCodeBasedOnFields() {
        PipelineRun a = PipelineRun.builder()
                .pipelineName("p")
                .runNo(1)
                .status(PipelineRun.Status.QUEUED)
                .build();

        PipelineRun b = PipelineRun.builder()
                .pipelineName("p")
                .runNo(1)
                .status(PipelineRun.Status.QUEUED)
                .build();

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
