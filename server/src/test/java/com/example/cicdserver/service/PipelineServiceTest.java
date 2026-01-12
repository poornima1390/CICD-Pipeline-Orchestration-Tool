package com.example.cicdserver.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.cicdserver.dto.JobStatusUpdate;
import com.example.cicdserver.dto.RunRequest;
import com.example.cicdserver.dto.RunStatusUpdate;
import com.example.cicdserver.dto.StageStatusUpdate;
import com.example.cicdserver.model.JobRun;
import com.example.cicdserver.model.PipelineRun;
import com.example.cicdserver.model.StageRun;
import com.example.cicdserver.repository.JobRunRepository;
import com.example.cicdserver.repository.PipelineRunRepository;
import com.example.cicdserver.repository.StageRunRepository;
import com.example.validator.PipelineValidator;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PipelineServiceTest {

    private PipelineService service;

    private PipelineRunRepository runRepo;
    private StageRunRepository stageRepo;
    private JobRunRepository jobRepo;

    @BeforeEach
    void setup() {
        runRepo = mock(PipelineRunRepository.class);
        stageRepo = mock(StageRunRepository.class);
        jobRepo = mock(JobRunRepository.class);

        service = new PipelineService(runRepo, stageRepo, jobRepo);

        // Override worker URL
        TestUtils.setField(service, "workerUrl", "http://worker");
    }

    // ------------------------------------------------------------
    //  CREATE + DISPATCH
    // ------------------------------------------------------------
    @Test
    void testCreateAndDispatchRunWithValidYaml() throws Exception {
        RunRequest req = new RunRequest();
        req.setPipelineYaml("stages:\n  build:\n    steps: []");
        req.setBranch("main");
        req.setCommit("abc");
        req.setProjectRoot("/root");

        PipelineRun saved = new PipelineRun();
        saved.setId(5L);
        saved.setPipelineName("inline-pipeline");

        when(runRepo.findMaxRunNoByPipelineName(anyString())).thenReturn(Optional.of(0));
        when(runRepo.save(any())).thenReturn(saved);

        try (MockedConstruction<PipelineValidator> mc = Mockito.mockConstruction(PipelineValidator.class,
                (mock, context) -> when(mock.validateYamlContent(anyString())).thenReturn(true))) {
            // Prevent thread from executing real HTTP
            TestUtils.mockExecuteThread();

            long id = service.createAndDispatchRun(req);
            assertEquals(5L, id);
        }
    }

    @Test
    void testCreateAndDispatchRunInvalidYamlThrows() {
        RunRequest req = new RunRequest();
        req.setPipelineYaml("bad yaml");
        req.setBranch("main");
        req.setCommit("abc");

        try (MockedConstruction<PipelineValidator> mc = Mockito.mockConstruction(PipelineValidator.class,
            (mock, context) -> when(mock.validateYamlContent(anyString())).thenReturn(false))) {

            assertThrows(IllegalArgumentException.class,
                () -> service.createAndDispatchRun(req));
        }
    }

    // ------------------------------------------------------------
    //  UPDATE RUN STATUS
    // ------------------------------------------------------------
    @Test
    void testUpdateRunStatus() {
        PipelineRun run = new PipelineRun();
        run.setId(1L);
        run.setBranch("main");

        when(runRepo.findById(1L)).thenReturn(Optional.of(run));

        RunStatusUpdate upd = new RunStatusUpdate("SUCCESS", "done");

        service.updateRunStatus(1L, upd);

        assertEquals(PipelineRun.Status.SUCCESS, run.getStatus());
        assertEquals("done", run.getMessage());
        assertNotNull(run.getCompletedAt());

        verify(runRepo).save(run);
    }

    // ------------------------------------------------------------
    //  UPSERT STAGE
    // ------------------------------------------------------------
    @Test
    void testUpsertStageCreatesNew() {
        PipelineRun run = new PipelineRun();
        run.setId(10L);
        run.setPipelineName("pipe");

        when(runRepo.findById(10L)).thenReturn(Optional.of(run));
        when(stageRepo.findByPipelineRunIdAndStageName(anyLong(), anyString()))
                .thenReturn(Optional.empty());
        when(stageRepo.save(any())).thenAnswer(inv -> {
            StageRun s = inv.getArgument(0);
            s.setId(123L);
            return s;
        });

        StageStatusUpdate upd = new StageStatusUpdate("build", "SUCCESS");

        service.upsertStage(10L, upd);
        verify(stageRepo).save(any());
    }

    @Test
    void testUpsertStageUpdatesExisting() {
        PipelineRun run = new PipelineRun();
        run.setId(10L);
        run.setPipelineName("pipe");

        StageRun stage = new StageRun();
        stage.setStageName("build");
        stage.setStatus(StageRun.Status.RUNNING);

        when(runRepo.findById(10L)).thenReturn(Optional.of(run));
        when(stageRepo.findByPipelineRunIdAndStageName(anyLong(), anyString()))
                .thenReturn(Optional.of(stage));

        StageStatusUpdate upd = new StageStatusUpdate("build", "FAILED");

        service.upsertStage(10L, upd);
        assertEquals(StageRun.Status.FAILED, stage.getStatus());
        verify(stageRepo).save(stage);
    }

    // ------------------------------------------------------------
    //  UPSERT JOB
    // ------------------------------------------------------------
    @Test
    void testUpsertJobCreatesStageAndJob() {
        PipelineRun run = new PipelineRun();
        run.setId(99L);
        run.setPipelineName("pipe");

        when(runRepo.findById(99L)).thenReturn(Optional.of(run));
        when(stageRepo.findByPipelineRunIdAndStageName(99L, "build"))
                .thenReturn(Optional.empty());
        Mockito.lenient().when(jobRepo.findByStageRunIdOrderByIdAsc(any()))
            .thenReturn(List.of());
        when(stageRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(jobRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        JobStatusUpdate upd = new JobStatusUpdate(
                "compile", "build", "SUCCESS", "log...", 1L, false
        );

        service.upsertJob(99L, upd);

        verify(jobRepo).save(any());
        verify(stageRepo, atLeastOnce()).save(any());
    }

    @Test
    void testUpsertJobUpdatesExisting() {
        PipelineRun run = new PipelineRun();
        run.setId(88L);
        run.setPipelineName("pipe");

        StageRun stage = new StageRun();
        stage.setId(1L);
        stage.setStageName("build");

        JobRun existing = new JobRun();
        existing.setJobName("compile");
        existing.setStatus(JobRun.Status.RUNNING);

        when(runRepo.findById(88L)).thenReturn(Optional.of(run));
        when(stageRepo.findByPipelineRunIdAndStageName(88L, "build"))
                .thenReturn(Optional.of(stage));
        when(jobRepo.findByStageRunIdOrderByIdAsc(stage.getId()))
                .thenReturn(List.of(existing));
        when(jobRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        JobStatusUpdate upd = new JobStatusUpdate(
                "compile", "build", "FAILED", "oops", 5L, false
        );

        service.upsertJob(88L, upd);

        assertEquals(JobRun.Status.FAILED, existing.getStatus());
        assertEquals("oops", existing.getLogs());
        assertEquals(5L, existing.getDurationSec());
        verify(jobRepo).save(existing);
    }
}
