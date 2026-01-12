package com.example.cicdserver.repository;

import com.example.cicdserver.model.PipelineRun;
import com.example.cicdserver.model.StageRun;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class StageRunRepositoryTest {

    @Autowired
    private StageRunRepository repo;

    @Autowired
    private PipelineRunRepository pipelineRepo;

    @Test
    void findByPipelineRunIdOrderByStartedAtAscShouldReturnSortedStages() {
        PipelineRun run = pipelineRepo.save(
                PipelineRun.builder()
                        .pipelineName("pipe")
                        .runNo(1)
                        .build()
        );

        StageRun s1 = StageRun.builder()
                .pipelineRun(run)
                .pipeline("pipe")
                .stageName("build")
                .status(StageRun.Status.RUNNING)
                .startedAt(LocalDateTime.now().minusMinutes(10))
                .build();

        StageRun s2 = StageRun.builder()
                .pipelineRun(run)
                .pipeline("pipe")
                .stageName("test")
                .status(StageRun.Status.RUNNING)
                .startedAt(LocalDateTime.now())
                .build();

        repo.saveAll(List.of(s1, s2));

        List<StageRun> results =
                repo.findByPipelineRunIdOrderByStartedAtAsc(run.getId());

        assertEquals(2, results.size());
        assertEquals("build", results.get(0).getStageName());
    }

    @Test
    void findByPipelineRunIdAndStageNameShouldReturnStage() {
        PipelineRun run = pipelineRepo.save(
                PipelineRun.builder().pipelineName("abc").runNo(1).build()
        );

        StageRun stage = StageRun.builder()
                .pipelineRun(run)
                .pipeline("abc")
                .stageName("deploy")
                .status(StageRun.Status.RUNNING)
                .build();

        repo.save(stage);

        var found = repo.findByPipelineRunIdAndStageName(run.getId(), "deploy");

        assertTrue(found.isPresent());
        assertEquals("deploy", found.get().getStageName());
    }
}
