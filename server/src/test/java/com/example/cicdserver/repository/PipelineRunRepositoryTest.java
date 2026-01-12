package com.example.cicdserver.repository;

import com.example.cicdserver.model.PipelineRun;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class PipelineRunRepositoryTest {

    @Autowired
    private PipelineRunRepository repo;

    @Test
    void findMaxRunNoByPipelineNameShouldReturnMaxRunNumber() {
        PipelineRun r1 = PipelineRun.builder()
                .pipelineName("pipeline")
                .runNo(1)
                .startedAt(LocalDateTime.now())
                .build();

        PipelineRun r2 = PipelineRun.builder()
                .pipelineName("pipeline")
                .runNo(5)
                .startedAt(LocalDateTime.now())
                .build();

        repo.save(r1);
        repo.save(r2);

        Optional<Integer> result = repo.findMaxRunNoByPipelineName("pipeline");
        assertTrue(result.isPresent());
        assertEquals(5, result.get());
    }

    @Test
    void findByPipelineNameAndRunNoShouldFindCorrectRun() {
        PipelineRun run = PipelineRun.builder()
                .pipelineName("build")
                .runNo(2)
                .build();

        repo.save(run);

        Optional<PipelineRun> result =
                repo.findByPipelineNameAndRunNo("build", 2);

        assertTrue(result.isPresent());
        assertEquals(2, result.get().getRunNo());
    }

    @Test
    void findByPipelineNameOrderByStartedAtDescShouldReturnSorted() {
        PipelineRun r1 = PipelineRun.builder()
                .pipelineName("x")
                .runNo(1)
                .startedAt(LocalDateTime.now().minusHours(2))
                .build();

        PipelineRun r2 = PipelineRun.builder()
                .pipelineName("x")
                .runNo(2)
                .startedAt(LocalDateTime.now())
                .build();

        repo.save(r1);
        repo.save(r2);

        var list = repo.findByPipelineNameOrderByStartedAtDesc("x");

        assertEquals(2, list.size());
        assertEquals(2, list.get(0).getRunNo());
    }
}
