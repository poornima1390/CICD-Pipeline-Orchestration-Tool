package com.example.cicdserver.repository;

import com.example.cicdserver.model.JobRun;
import com.example.cicdserver.model.PipelineRun;
import com.example.cicdserver.model.StageRun;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
class JobRunRepositoryTest {

    @Autowired
    private JobRunRepository repo;

    @Autowired
    private StageRunRepository stageRepo;

    @Autowired
    private PipelineRunRepository pipelineRepo;

    @Test
void findByStageRunIdOrderByIdAscShouldReturnJobList() {

    PipelineRun run = pipelineRepo.save(
            PipelineRun.builder().pipelineName("p").runNo(1).build()
    );

    StageRun stage = stageRepo.save(
            StageRun.builder()
                    .pipelineRun(run)
                    .pipeline("p")
                    .stageName("build")
                    .status(StageRun.Status.RUNNING)
                    .build()
    );

    // inline the saves — removes dead store warnings
    repo.save(JobRun.builder()
            .pipelineRun(run)
            .stageRun(stage)
            .pipeline("p")
            .stage("build")
            .jobName("compile")
            .status(JobRun.Status.RUNNING)
            .build());

    repo.save(JobRun.builder()
            .pipelineRun(run)
            .stageRun(stage)
            .pipeline("p")
            .stage("build")
            .jobName("package")
            .status(JobRun.Status.RUNNING)
            .build());

    List<JobRun> results = repo.findByStageRunIdOrderByIdAsc(stage.getId());

    assertEquals(2, results.size());
    assertEquals("compile", results.get(0).getJobName());
}

}
